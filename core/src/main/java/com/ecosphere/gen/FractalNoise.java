package com.ecosphere.gen;

import java.util.Objects;

/** Demonstrates composition and polymorphism using the Decorator pattern for octave noise. */
public final class FractalNoise implements NoiseGenerator {
    private final NoiseGenerator source;
    private final int octaves;
    private final double persistence;
    private final double lacunarity;
    private final double frequency;

    public FractalNoise(NoiseGenerator source, int octaves, double persistence,
                        double lacunarity, double frequency) {
        this.source = Objects.requireNonNull(source, "source");
        if (octaves < 1 || octaves > 32 || !Double.isFinite(persistence)
                || persistence < 0 || persistence > 1 || !Double.isFinite(lacunarity)
                || lacunarity < 1 || !Double.isFinite(frequency) || frequency <= 0
                || !Double.isFinite(frequency * Math.pow(lacunarity, octaves - 1))) {
            throw new IllegalArgumentException("Invalid fractal noise configuration");
        }
        this.octaves = octaves;
        this.persistence = persistence;
        this.lacunarity = lacunarity;
        this.frequency = frequency;
    }

    @Override
    public double sample(double x, double y) {
        double amplitude = 1;
        double scale = frequency;
        double total = 0;
        double weights = 0;
        for (int octave = 0; octave < octaves; octave++) {
            total += source.sample(x * scale, y * scale) * amplitude;
            weights += amplitude;
            amplitude *= persistence;
            scale *= lacunarity;
        }
        return Math.clamp(total / weights, -1.0, 1.0);
    }
}
