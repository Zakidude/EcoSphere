package com.ecosphere.sim;

import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.entity.LivingThing;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.species.*;
import com.ecosphere.world.*;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Demonstrates deterministic dependency injection and polymorphic fixed-step lifecycle testing. */
class SimulationTest {
    private Simulation simulation(long seed) {
        TerrainGenerator terrain = new TerrainGenerator(seed);
        return new Simulation(terrain, new ChunkManager(terrain), new Random(seed));
    }

    @Test
    void populationCoversWholeWorldWithValidHabitatsAndDeterministicIdsAndPositions() {
        Simulation first = simulation(42);
        Simulation second = simulation(42);
        Simulation different = simulation(7);
        first.populate(); second.populate(); different.populate();
        long animals=first.entities().stream().filter(e->e.species().isAnimal()).count();
        assertTrue(animals>=1500 && animals<=2500,"Initial animals: "+animals);
        for (SpeciesType type : SpeciesType.values())assertTrue(first.counts().get(type)>0);
        assertEquals(first.entities().size(),second.entities().size());
        var occupied=new java.util.HashSet<Integer>();
        boolean differs = false;
        for (int i = 0; i < first.entities().size(); i++) {
            LivingThing a = first.entities().get(i);
            LivingThing b = second.entities().get(i);
            assertEquals(a.id(), b.id());
            assertEquals(a.species(), b.species());
            assertEquals(a.x(), b.x());
            assertEquals(a.y(), b.y());
            assertTrue(a.habitat().contains(first.terrain().tileAt((int) a.x(), (int) a.y()).biome()));
            assertTrue(a.config().acceptsHabitat(first.terrain(),a.x(),a.y()));
            occupied.add((a.x()>=2048?1:0)+(a.y()>=2048?2:0));
            if(i<different.entities().size())differs |= a.x() != different.entities().get(i).x();
        }
        assertTrue(differs);assertEquals(4,occupied.size());
        assertEquals(0, first.chunks().loadedChunkCount());
        assertThrows(UnsupportedOperationException.class, () -> first.entities().clear());
        assertThrows(IllegalStateException.class, first::populate);
    }

    @Test
    void fixedStepsPreserveRemaindersSpeedPauseAndRemoveDeadEntities() {
        Simulation sim = simulation(42);
        CountingThing thing = new CountingThing();
        sim.addEntity(thing);
        sim.advance(0.024);
        assertEquals(0, thing.calls);
        sim.advance(0.026);
        assertEquals(1, thing.calls);
        sim.setSpeed(2);
        sim.advance(0.1);
        assertEquals(5, thing.calls);
        sim.togglePause(); sim.advance(10);
        assertTrue(sim.isPaused());
        assertEquals(5, thing.calls);
        sim.togglePause();
        sim.setSpeed(1); sim.advance(0.75);
        assertEquals(20, thing.calls);
        assertEquals(1, WorldClock.getInstance().time(), 1e-9);
        thing.die(); sim.advance(0.05);
        assertTrue(sim.entities().isEmpty());
    }

    @Test
    void framePartitionDoesNotChangeSimulationAndInputsAreGuarded() {
        Simulation first = simulation(42);
        Simulation second = simulation(42);
        first.addEntity(new Deer(1, 0, 0)); second.addEntity(new Deer(1, 0, 0));
        first.advance(1);
        for (int i = 0; i < 100; i++) { second.advance(0.01); }
        assertEquals(first.stepCount(), second.stepCount());
        assertEquals(first.entities().getFirst().energy(), second.entities().getFirst().energy());
        assertEquals(first.entities().getFirst().age(), second.entities().getFirst().age());
        assertThrows(IllegalArgumentException.class, () -> first.addEntity(new Deer(1, 0, 0)));
        assertThrows(IllegalArgumentException.class, () -> first.advance(-1));
        assertThrows(IllegalArgumentException.class, () -> first.setSpeed(0));
        assertThrows(IllegalArgumentException.class, () -> first.setSpeed(Double.NaN));
    }

    /** Demonstrates a concrete test hook for counting polymorphic template updates. */
    private static final class CountingThing extends LivingThing {
        private int calls;
        private CountingThing() { super(10000, 0, 0, 1000, 10, 10, 1, 0, SpeciesType.GRASS, Set.of(Biome.GRASSLAND)); }
        @Override protected void onUpdate(double dt) { calls++; }
    }
}
