package com.ecosphere.world;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/** Demonstrates encapsulation by verifying the immutable tile value contract. */
class TileTest {
    @Test
    void storesValuesAndSupportsValueEquality() {
        Tile tile = new Tile(0.5, 0.6, 0.7, Biome.FOREST);
        Tile equal = new Tile(0.5, 0.6, 0.7, Biome.FOREST);
        assertEquals(0.5, tile.elevation());
        assertEquals(0.6, tile.moisture());
        assertEquals(0.7, tile.temperature());
        assertEquals(Biome.FOREST, tile.biome());
        assertEquals(tile, equal);
        assertEquals(tile.hashCode(), equal.hashCode());
        assertNotEquals(tile, new Tile(0.4, 0.6, 0.7, Biome.FOREST));
        assertNotEquals(tile, new Tile(0.5, 0.4, 0.7, Biome.FOREST));
        assertNotEquals(tile, new Tile(0.5, 0.6, 0.4, Biome.FOREST));
        assertNotEquals(tile, new Tile(0.5, 0.6, 0.7, Biome.GRASSLAND));
        assertNotEquals(tile, null);
        assertNotEquals(tile, "tile");
        assertDoesNotThrow(() -> new Tile(0, 1, 0, Biome.OCEAN));
    }

    @Test
    void rejectsOutOfRangeAndMissingValues() {
        for (double value : new double[] {-0.01, 1.01, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> new Tile(value, 0.5, 0.5, Biome.FOREST));
            assertThrows(IllegalArgumentException.class, () -> new Tile(0.5, value, 0.5, Biome.FOREST));
            assertThrows(IllegalArgumentException.class, () -> new Tile(0.5, 0.5, value, Biome.FOREST));
        }
        assertThrows(NullPointerException.class, () -> new Tile(0.5, 0.5, 0.5, null));
    }
}
