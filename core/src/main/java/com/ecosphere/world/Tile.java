package com.ecosphere.world;

import java.util.Objects;

/** Demonstrates encapsulation with an immutable terrain value object. */
public final class Tile {
    private final double elevation;
    private final double moisture;
    private final double temperature;
    private final Biome biome;

    public Tile(double elevation, double moisture, double temperature, Biome biome) {
        requireUnit(elevation);
        requireUnit(moisture);
        requireUnit(temperature);
        this.elevation = elevation;
        this.moisture = moisture;
        this.temperature = temperature;
        this.biome = Objects.requireNonNull(biome, "biome");
    }

    private static void requireUnit(double value) {
        if (!Double.isFinite(value) || value < 0 || value > 1) {
            throw new IllegalArgumentException("Terrain values must be finite and in [0, 1]");
        }
    }

    public double elevation() { return elevation; }
    public double moisture() { return moisture; }
    public double temperature() { return temperature; }
    public Biome biome() { return biome; }

    @Override
    public boolean equals(Object other) {
        if (this == other) { return true; }
        if (other == null || getClass() != other.getClass()) { return false; }
        Tile tile = (Tile) other;
        return Double.compare(elevation, tile.elevation) == 0
                && Double.compare(moisture, tile.moisture) == 0
                && Double.compare(temperature, tile.temperature) == 0 && biome == tile.biome;
    }

    @Override
    public int hashCode() {
        return Objects.hash(elevation, moisture, temperature, biome);
    }
}
