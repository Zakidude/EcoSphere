package com.ecosphere.gen;

import com.ecosphere.world.Biome;

/** Demonstrates polymorphism as a threshold-based biome classification Strategy. */
public final class WhittakerBiomeMapper implements BiomeMapper {
    private static final double SEA_LEVEL = 0.35;
    private static final double BEACH_LIMIT = 0.38;
    private static final double MOUNTAIN_LEVEL = 0.84;
    private static final double SNOW_LEVEL = 0.67;
    private static final double COLD_TEMPERATURE = 0.23;
    private static final double HOT_TEMPERATURE = 0.46;
    private static final double DRY_MOISTURE = 0.50;
    private static final double WET_MOISTURE = 0.45;

    /** Exact elevation-only projection uses the same named thresholds as full biome mapping. */
    public static com.ecosphere.world.TerrainSurface surface(double elevation) {
        if(elevation<SEA_LEVEL)return com.ecosphere.world.TerrainSurface.WATER;
        if(elevation>MOUNTAIN_LEVEL)return com.ecosphere.world.TerrainSurface.MOUNTAIN;
        return com.ecosphere.world.TerrainSurface.LAND;
    }
    @Override
    public Biome map(double elevation, double moisture, double temperature) {
        if (elevation < SEA_LEVEL) { return Biome.OCEAN; }
        if (elevation < BEACH_LIMIT) { return Biome.BEACH; }
        if (elevation > MOUNTAIN_LEVEL) { return Biome.MOUNTAIN; }
        if (elevation > SNOW_LEVEL && temperature < COLD_TEMPERATURE) { return Biome.SNOW; }
        if (temperature < COLD_TEMPERATURE) { return Biome.TUNDRA; }
        if (temperature >= HOT_TEMPERATURE && moisture < DRY_MOISTURE) { return Biome.DESERT; }
        if (temperature < HOT_TEMPERATURE && moisture >= WET_MOISTURE) { return Biome.FOREST; }
        return Biome.GRASSLAND;
    }
}
