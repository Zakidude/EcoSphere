package com.ecosphere.sim;

import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.entity.LivingThing;
import com.ecosphere.species.*;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Demonstrates Factory verification and constructor-configured species polymorphism. */
class EntityFactoryTest {
    @Test
    void createsCorrectSubclassesWithUniqueIdsAndDistinctConfiguration() {
        EntityFactory factory = new EntityFactory();
        List<Class<?>> classes = List.of(Deer.class, Rabbit.class, Wolf.class, Fox.class, Grass.class, Tree.class, Camel.class, Goat.class, PolarBear.class, Shrub.class, Vulture.class);
        var ids = new HashSet<Long>();
        var configurations = new HashSet<SpeciesConfig>();
        for (SpeciesType type : SpeciesType.values()) {
            LivingThing entity = factory.create(type, 1, 2);
            assertEquals(classes.get(type.ordinal()), entity.getClass());
            assertEquals(type, entity.species());
            assertTrue(ids.add(entity.id()));
            assertTrue(configurations.add(entity.config()),"Each species must have distinct complete stats");
        }
        assertEquals(11, ids.size());
        assertThrows(NullPointerException.class, () -> factory.create(null, 0, 0));
    }
}
