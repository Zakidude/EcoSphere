package com.ecosphere.gen;

import com.ecosphere.world.Biome;

/** Demonstrates abstraction: the Strategy interface for terrain classification. */
@FunctionalInterface
public interface BiomeMapper {
    /** Classifies normalized elevation, moisture, and temperature values. */
    Biome map(double elevation, double moisture, double temperature);
}
