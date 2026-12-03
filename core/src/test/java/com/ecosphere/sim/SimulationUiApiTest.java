package com.ecosphere.sim;
import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.entity.*;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.species.*;
import com.ecosphere.world.*;
import com.ecosphere.event.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Demonstrates guarded UI commands, spatial selection, and Observer consistency without a graphics dependency. */
class SimulationUiApiTest {
    private Simulation simulation(Biome biome) {
        var terrain=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->biome);
        return new Simulation(terrain,new ChunkManager(terrain),new Random(42));
    }
    @Test void spawnChecksHabitatBoundsCapsAndPublishesBornWithGridMembership() {
        Simulation sim=simulation(Biome.GRASSLAND); List<SimEvent> events=new ArrayList<>(); sim.events().subscribe(events::add);
        var entity=sim.spawn(SpeciesType.RABBIT,10.5,20.5).orElseThrow();
        assertEquals(10.5,entity.x()); assertEquals(SpeciesType.RABBIT,entity.species());
        assertSame(entity,sim.findNearest(10.5,20.5,0).orElseThrow());
        assertEquals(1,sim.counts().get(SpeciesType.RABBIT)); assertEquals(SimEvent.Type.BORN,events.getFirst().type());
        assertTrue(simulation(Biome.OCEAN).spawn(SpeciesType.RABBIT,10,20).isEmpty());
        assertTrue(simulation(Biome.MOUNTAIN).spawn(SpeciesType.WOLF,10,20).isEmpty());
        for(double x:new double[]{-1,4096,Double.NaN,Double.POSITIVE_INFINITY})assertTrue(sim.spawn(SpeciesType.RABBIT,x,20).isEmpty());
        assertTrue(sim.spawn(SpeciesType.RABBIT,0,4096).isEmpty());
        Simulation trees=simulation(Biome.FOREST);
        int cap=SpeciesConfig.forType(SpeciesType.TREE).hardCap();
        for(int i=0;i<cap;i++)assertTrue(trees.spawn(SpeciesType.TREE,100,100).isPresent());
        assertFalse(trees.canSpawn(SpeciesType.TREE,100,100)); assertTrue(trees.spawn(SpeciesType.TREE,100,100).isEmpty());
    }
    @Test void invalidSpawnDoesNotConsumeIdsOrSeededRandomState() {
        Simulation a=simulation(Biome.GRASSLAND),b=simulation(Biome.GRASSLAND);
        a.spawn(SpeciesType.RABBIT,-1,0);
        LivingThing first=a.spawn(SpeciesType.RABBIT,100,100).orElseThrow(), second=b.spawn(SpeciesType.RABBIT,100,100).orElseThrow();
        assertEquals(first.id(),second.id()); a.advance(1);b.advance(1);
        assertEquals(first.x(),second.x());assertEquals(first.y(),second.y());
    }
    @Test void removalIsImmediateIdempotentAndNotifiesBeforeSourceLeavesEvenWhenPaused() {
        Simulation sim=simulation(Biome.GRASSLAND); var entity=sim.spawn(SpeciesType.RABBIT,100,100).orElseThrow();
        List<SimEvent> events=new ArrayList<>(); sim.events().subscribe(event->{events.add(event);assertTrue(sim.entities().contains(entity));});
        sim.togglePause(); assertTrue(sim.remove(entity)); assertFalse(sim.remove(entity));
        assertEquals(1,events.size()); assertEquals(DeathCause.REMOVED,events.getFirst().cause());
        assertTrue(sim.entities().isEmpty()); assertTrue(sim.findNearest(100,100,1).isEmpty());
        assertEquals(0,sim.spatialGrid().size());assertEquals(0,sim.counts().get(SpeciesType.RABBIT));
        assertEquals(1,sim.populationTracker().deaths().get(DeathCause.REMOVED));
        sim.togglePause();sim.advance(.05);assertEquals(1,events.size());
        assertFalse(sim.remove(new Rabbit(999,0,0)));
    }
    @Test void nearestUsesRadiusAndStableTiesSkipsDeadAndReflectsMovedBuckets() {
        Simulation sim=simulation(Biome.GRASSLAND);
        var a=sim.spawn(SpeciesType.RABBIT,99,100).orElseThrow(); var b=sim.spawn(SpeciesType.RABBIT,101,100).orElseThrow();
        assertSame(a,sim.findNearest(100,100,1).orElseThrow()); assertTrue(sim.findNearest(100,100,.9).isEmpty());
        a.die(); assertSame(b,sim.findNearest(100,100,1).orElseThrow());
        ((Animal)b).moveTo(150,150); sim.advance(.05);
        assertTrue(sim.findNearest(100,100,1).isEmpty());assertSame(b,sim.findNearest(b.x(),b.y(),0).orElseThrow());
        assertThrows(IllegalArgumentException.class,()->sim.findNearest(0,0,-1));
    }
}
