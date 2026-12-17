package com.ecosphere.world;

/** Demonstrates abstraction: immutable traversal categories omit moisture and temperature. */
public enum TerrainSurface {
    WATER, LAND, MOUNTAIN;
    public static TerrainSurface fromBiome(Biome biome) {
        return switch(biome) {case OCEAN -> WATER;case MOUNTAIN -> MOUNTAIN;default -> LAND;};
    }
}
