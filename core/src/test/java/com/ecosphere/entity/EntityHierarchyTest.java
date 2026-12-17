package com.ecosphere.entity;

import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.sim.EntityFactory;
import com.ecosphere.species.*;
import com.ecosphere.world.Biome;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Demonstrates tests of lifecycle encapsulation, inherited metabolism, and interface polymorphism. */
class EntityHierarchyTest {
    @ParameterizedTest
    @EnumSource(SpeciesType.class)
    void everySpeciesAgesHasValidStatsAndDiesAtItsMaximumAge(SpeciesType type) {
        LivingThing entity = new EntityFactory().create(type, 12.5, 23.5);
        assertEquals(type, entity.species());
        assertEquals(12.5, entity.x());
        assertEquals(23.5, entity.y());
        assertTrue(entity.size() > 0);
        assertTrue(entity.color() >= 0 && entity.color() <= 0xffffff);
        assertFalse(entity.habitat().contains(Biome.OCEAN));
        assertEquals(type==SpeciesType.GOAT,entity.habitat().contains(Biome.MOUNTAIN));
        assertThrows(UnsupportedOperationException.class, () -> entity.habitat().clear());
        entity.update(1);
        assertEquals(1, entity.age());
        entity.update(entity.maxAge());
        assertFalse(entity.isAlive());
        assertEquals(entity.maxAge(), entity.age());
        double energy = entity.energy();
        entity.update(10);
        entity.gainEnergy(100);
        assertEquals(entity.maxAge(), entity.age());
        assertEquals(energy, entity.energy());
        entity.die();
    }

    @Test
    void energyClampsAndRejectsInvalidAmounts() {
        LivingThing grass = new Grass(1, 0, 0);
        grass.consumeEnergy(10000);
        assertEquals(0, grass.energy());
        grass.gainEnergy(10000);
        assertEquals(grass.maxEnergy(), grass.energy());
        for (double bad : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> grass.consumeEnergy(bad));
            assertThrows(IllegalArgumentException.class, () -> grass.gainEnergy(bad));
            assertThrows(IllegalArgumentException.class, () -> grass.update(bad));
        }
        assertThrows(IllegalArgumentException.class, () -> new Deer(0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Deer(1, Double.NaN, 0));
    }

    @Test
    void animalsDrainStarveAndExposeMovementWithoutWandering() {
        Animal rabbit = new Rabbit(1, 10, 20);
        double initial = rabbit.energy();
        rabbit.update(2);
        assertEquals(initial - 2 * rabbit.energyDrain(), rabbit.energy(), 1e-9);
        assertTrue(rabbit.hunger() > 0);
        rabbit.gainEnergy(100);
        assertEquals(0, rabbit.hunger());
        assertEquals(10, rabbit.x());
        Movable moving = rabbit;
        assertTrue(moving.speed() > 0);
        moving.moveTo(30, 40);
        assertEquals(30, moving.x());
        assertThrows(IllegalArgumentException.class, () -> moving.moveTo(Double.NaN, 0));
        rabbit.consumeEnergy(rabbit.maxEnergy());
        assertFalse(rabbit.isAlive());
        moving.moveTo(50, 50);
        assertEquals(30, moving.x());
        assertEquals(DietType.PLANTS, rabbit.diet());
        assertEquals(DietType.ANIMALS, new Wolf(2, 0, 0).diet());
        Animal wolf = new Wolf(3, 0, 0);
        wolf.update(wolf.maxEnergy() / wolf.energyDrain());
        assertFalse(wolf.isAlive());
    }

    @Test
    void plantsGrowWithoutMovementAndCanBeEatenOnce() {
        for (Plant plant : new Plant[] {new Grass(1, 0, 0), new Tree(2, 0, 0)}) {
            double initial = plant.energy();
            plant.update(10);
            assertEquals(initial + 10 * plant.growthRate(), plant.energy(), 1e-9);
            Edible edible = plant;
            if (plant.species()==SpeciesType.TREE) {
                assertEquals(0,edible.energyValue()); edible.beEaten(); assertTrue(plant.isAlive()); continue;
            }
            assertEquals(plant.energy(), edible.energyValue());
            edible.beEaten();
            edible.beEaten();
            assertFalse(plant.isAlive());
            assertEquals(0, edible.energyValue());
        }
    }

    @Test
    void templateHookIsCalledOnlyForRemainingLifespanAndReproductionContractIsUsable() {
        TestThing thing = new TestThing(1);
        thing.update(3);
        assertEquals(2, thing.elapsed);
        assertFalse(thing.isAlive());
        assertEquals(DeathCause.OLD_AGE,thing.deathCause());
        thing.update(1);
        assertEquals(2, thing.elapsed);
        Reproducible parent = new TestThing(2);
        assertTrue(parent.canReproduce());
        assertNotEquals(2, parent.reproduce().id());
    }

    /** Test specialization demonstrates the lifecycle hook and future reproduction interface. */
    private static final class TestThing extends LivingThing implements Reproducible {
        private double elapsed;
        private TestThing(long id) {
            super(id, 0, 0, 2, 10, 5, 1, 0, SpeciesType.GRASS, Set.of(Biome.GRASSLAND));
        }
        @Override protected void onUpdate(double dt) { elapsed += dt; }
        @Override public boolean canReproduce() { return isAlive(); }
        @Override public LivingThing reproduce() { return new TestThing(id() + 1); }
    }
}
