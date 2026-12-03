package com.ecosphere.world;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

/** Demonstrates encapsulation by checking biome metadata through public accessors. */
class BiomeTest {
    @Test
    void allEightBiomesHaveDistinctNamesAndRgbColors() {
        var colors = new HashSet<Integer>();
        var names = new HashSet<String>();
        assertEquals(8, Biome.values().length);
        for (Biome biome : Biome.values()) {
            assertFalse(biome.displayName().isBlank());
            assertTrue(names.add(biome.displayName()));
            for (int component : new int[] {biome.red(), biome.green(), biome.blue()}) {
                assertTrue(component >= 0 && component <= 255);
            }
            assertTrue(colors.add((biome.red() << 16) | (biome.green() << 8) | biome.blue()));
        }
    }
}
