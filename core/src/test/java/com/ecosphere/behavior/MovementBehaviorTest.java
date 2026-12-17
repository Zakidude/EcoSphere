package com.ecosphere.behavior;
import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.entity.*;
import com.ecosphere.species.*;
import com.ecosphere.world.*;
import com.ecosphere.gen.TerrainGenerator;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Demonstrates Strategy and Composite verification through deterministic steering and movement. */
class MovementBehaviorTest {
    private TerrainGenerator land() {
        return new TerrainGenerator((x,y)->0, (x,y)->0, (x,y)->0, (e,m,t)->Biome.GRASSLAND);
    }
    @Test void perceptionClassifiesDietPeersAndNearestThreatWithStableTies() {
        Rabbit rabbit = new Rabbit(1, 100, 100);
        SpatialGrid grid = new SpatialGrid(); grid.insert(rabbit);
        Wolf far = new Wolf(2, 120, 100); Fox near = new Fox(3, 105, 100);
        Rabbit peer = new Rabbit(4, 101, 100); Wolf outside = new Wolf(5, 200, 100);
        for (LivingThing e : List.of(far, near, peer, outside)) { grid.insert(e); }
        Perception seen = new Perception(rabbit, grid);
        assertEquals(List.of(near, far), seen.predators());
        assertEquals(List.of(peer), seen.sameSpecies());
        assertTrue(seen.prey().isEmpty());
        assertEquals(Set.of(SpeciesType.DEER, SpeciesType.RABBIT), far.preyTypes());
        assertEquals(Set.of(SpeciesType.RABBIT), near.preyTypes());
        assertThrows(UnsupportedOperationException.class, () -> seen.predators().clear());
    }
    @Test void reusedPerceptionRefreshesWithoutLeakingOrDuplicatingOldResults() {
        var rabbit=new Rabbit(1,100,100);var wolf=new Wolf(2,105,100);var grid=new SpatialGrid();grid.insert(rabbit);grid.insert(wolf);
        var perception=new Perception(rabbit,grid);assertEquals(List.of(wolf),perception.predators());
        wolf.moveTo(300,300);grid.update(wolf);perception.refresh(rabbit,grid);assertTrue(perception.predators().isEmpty());
        wolf.moveTo(101,100);grid.update(wolf);perception.refresh(rabbit,grid);perception.refresh(rabbit,grid);assertEquals(List.of(wolf),perception.predators());
    }
    @Test void herbivoreFleesAndRuntimeSwapChangesDirection() {
        Rabbit rabbit = new Rabbit(1, 100, 100); Wolf wolf = new Wolf(2, 105, 100);
        SpatialGrid grid = new SpatialGrid(); grid.insert(rabbit); grid.insert(wolf);
        rabbit.configureBehavior(new Random(42));
        rabbit.prepareMovement(grid, .05); rabbit.applyMovement(land(), .05);
        assertTrue(rabbit.x() < 100);
        assertEquals(100 - rabbit.speed() * rabbit.config().fleeFactor() * .05, rabbit.x(), 1e-9);
        double previous = rabbit.x();
        rabbit.setBehavior((self, seen, dt) -> new Steering(1, 0, 1));
        rabbit.prepareMovement(grid, .05); rabbit.applyMovement(land(), .05);
        assertTrue(rabbit.x() > previous);
        assertThrows(NullPointerException.class, () -> rabbit.setBehavior(null));
    }
    @Test void predatorChasesAndStopsAtContactWithoutKilling() {
        Wolf wolf = new Wolf(1, 100, 100); Rabbit prey = new Rabbit(2, 110, 100);
        SpatialGrid grid = new SpatialGrid(); grid.insert(wolf); grid.insert(prey);
        wolf.consumeEnergy(wolf.maxEnergy()*.3);
        wolf.configureBehavior(new Random(42));
        for (int i = 0; i < 100; i++) {
            wolf.prepareMovement(grid, .05); wolf.applyMovement(land(), .05); grid.update(wolf);
        }
        assertTrue(wolf.x() > 100);
        assertTrue(Math.hypot(wolf.x()-prey.x(), wolf.y()-prey.y()) >= (wolf.size()+prey.size())/2 - 1e-9);
        assertTrue(prey.isAlive()); assertEquals(prey.maxEnergy(), prey.energy());
        assertNull(new HuntBehavior().decide(wolf, new Perception(wolf, new SpatialGrid()), .05));
    }
    @Test void priorityUsesFirstApplicableIncludingStopAndFallsBackWhenAbsent() {
        Rabbit rabbit = new Rabbit(1, 0, 0); var seen = new Perception(rabbit, new SpatialGrid());
        Steering stop = new Steering(0, 0, 0);
        BehaviorStrategy failIfCalled = (a,p,dt) -> { fail("Later strategy ran"); return null; };
        assertSame(stop, new PriorityBehavior(List.of((a,p,dt)->null, (a,p,dt)->stop, failIfCalled)).decide(rabbit,seen,.05));
        assertNull(new PriorityBehavior(List.of()).decide(rabbit,seen,.05));
        assertNull(new FleeBehavior().decide(rabbit, seen, .05));
    }
    @Test void seededWanderIsSmoothAndOccasionallyPauses() {
        WanderBehavior first = new WanderBehavior(new Random(42)), second = new WanderBehavior(new Random(42));
        Rabbit rabbit = new Rabbit(1, 100, 100); var seen = new Perception(rabbit, new SpatialGrid());
        Steering previous = null; boolean paused = false, moved = false;
        for (int i = 0; i < 2000; i++) {
            Steering current = first.decide(rabbit,seen,.05);
            assertEquals(current, second.decide(rabbit,seen,.05));
            paused |= current.speedFactor()==0; moved |= current.speedFactor()>0;
            if (previous != null && previous.speedFactor()>0 && current.speedFactor()>0) {
                assertTrue(Math.hypot(current.dx()-previous.dx(), current.dy()-previous.dy()) < .04);
            }
            previous = current;
        }
        assertTrue(paused && moved);
    }
    @Test void steeringNormalizesAndValidatesAndInterpolationUsesPreviousTick() {
        assertEquals(new Steering(1,0,1), new Steering(20,0,1));
        assertThrows(IllegalArgumentException.class, () -> new Steering(Double.NaN,0,1));
        assertThrows(IllegalArgumentException.class, () -> new Steering(0,0,3));
        Rabbit rabbit = new Rabbit(1, 10, 20); rabbit.beginTick(); rabbit.moveTo(20,40);
        assertEquals(15, rabbit.interpolatedX(.5)); assertEquals(30, rabbit.interpolatedY(.5));
        assertEquals(10, rabbit.interpolatedX(-1)); assertEquals(20, rabbit.interpolatedX(2));
    }
    @Test void movementSlidesAlongObstaclesAndStaysInsideWorldWithoutTunneling() {
        TerrainGenerator wall = new TerrainGenerator((x,y)->x, (x,y)->0, (x,y)->0,
                (e,m,t)->e > .8 ? Biome.OCEAN : Biome.GRASSLAND);
        Rabbit rabbit = new Rabbit(1, 0, 10);
        rabbit.setBehavior((a,p,dt)->new Steering(1,1,1));
        rabbit.prepareMovement(new SpatialGrid(), 1); rabbit.applyMovement(wall, 1);
        assertTrue(rabbit.x() < 1); assertTrue(rabbit.y() > 10);
        rabbit.moveTo(4095.9, 4095.9);
        rabbit.prepareMovement(new SpatialGrid(),1); rabbit.applyMovement(land(),1);
        assertTrue(rabbit.x() < 4096 && rabbit.y() < 4096);
    }
}
