package com.ecosphere.world;

import com.ecosphere.gen.TerrainGenerator;
import java.util.Objects;

/** Demonstrates composition and encapsulation with an immutable 32 by 32 tile grid. */
public final class Chunk {
    private static final int SIZE = 32;
    private final int chunkX;
    private final int chunkY;
    private final Tile[][] tiles = new Tile[SIZE][SIZE];

    public Chunk(TerrainGenerator generator, int cx, int cy) {
        Objects.requireNonNull(generator, "generator");
        chunkX = cx;
        chunkY = cy;
        int originX = Math.multiplyExact(cx, SIZE);
        int originY = Math.multiplyExact(cy, SIZE);
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                tiles[x][y] = generator.tileAt(Math.addExact(originX, x), Math.addExact(originY, y));
            }
        }
    }

    public static int size() { return SIZE; }
    public int chunkX() { return chunkX; }
    public int chunkY() { return chunkY; }

    /** Returns a tile by local coordinates, each in [0, 31]. */
    public Tile tileAt(int x, int y) {
        Objects.checkIndex(x, SIZE);
        Objects.checkIndex(y, SIZE);
        return tiles[x][y];
    }
}
