package com.ecosphere.world;

import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.gen.TerrainGenerator;
import org.junit.jupiter.api.Test;

/** Demonstrates encapsulation by checking chunk access, boundaries, and coordinate translation. */
class ChunkTest {
    @Test
    void allTilesIncludingEdgesMatchWorldCoordinatesInAnyChunkOrder() {
        TerrainGenerator generator = new TerrainGenerator(42);
        int[][] coordinates = {{1, 0}, {-1, -1}, {0, 0}, {0, -1}, {-1, 0}, {1, 1}};
        for (int[] coordinate : coordinates) {
            int cx = coordinate[0];
            int cy = coordinate[1];
            Chunk chunk = new Chunk(generator, cx, cy);
            assertEquals(32, Chunk.size());
            assertEquals(cx, chunk.chunkX());
            assertEquals(cy, chunk.chunkY());
            for (int x = 0; x < Chunk.size(); x++) {
                for (int y = 0; y < Chunk.size(); y++) {
                    assertEquals(generator.tileAt(cx * 32 + x, cy * 32 + y), chunk.tileAt(x, y));
                }
            }
        }
        Chunk left = new Chunk(generator, -1, 0);
        Chunk right = new Chunk(generator, 0, 0);
        for (int y = 0; y < 32; y++) {
            assertEquals(generator.tileAt(-1, y), left.tileAt(31, y));
            assertEquals(generator.tileAt(0, y), right.tileAt(0, y));
        }
    }

    @Test
    void rejectsInvalidLocalCoordinatesAndWorldOverflow() {
        TerrainGenerator generator = new TerrainGenerator(42);
        Chunk chunk = new Chunk(generator, 0, 0);
        assertThrows(IndexOutOfBoundsException.class, () -> chunk.tileAt(-1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> chunk.tileAt(32, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> chunk.tileAt(0, -1));
        assertThrows(IndexOutOfBoundsException.class, () -> chunk.tileAt(0, 32));
        assertThrows(ArithmeticException.class, () -> new Chunk(generator, Integer.MAX_VALUE, 0));
        assertThrows(ArithmeticException.class, () -> new Chunk(generator, 0, Integer.MIN_VALUE));
        assertThrows(NullPointerException.class, () -> new Chunk(null, 0, 0));
    }
}
