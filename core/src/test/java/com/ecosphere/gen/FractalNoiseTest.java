package com.ecosphere.gen;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/** Demonstrates composition by verifying the noise Decorator with injected strategies. */
class FractalNoiseTest {
    @Test
    void scalesOctavesAndNormalizesAmplitude() {
        NoiseGenerator linear = (x, y) -> x + y;
        NoiseGenerator noise = new FractalNoise(linear, 3, 0.5, 2, 0.1);
        // Inputs 0.1, 0.2, 0.4 weighted by 1, 0.5, 0.25.
        assertEquals(0.3 / 1.75, noise.sample(1, 0), 1e-12);
        assertEquals(0.1, new FractalNoise(linear, 1, 0.5, 2, 0.1).sample(1, 0), 1e-12);
        assertEquals(0.1, new FractalNoise(linear, 3, 0, 2, 0.1).sample(1, 0), 1e-12);
        assertEquals(1, new FractalNoise((x, y) -> 1, 8, 1, 2, 1).sample(17, -8));
        assertEquals(-1, new FractalNoise((x, y) -> -1, 8, 1, 2, 1).sample(17, -8));
    }

    @Test
    void staysBoundedAcrossNegativeAndPositiveCoordinates() {
        NoiseGenerator noise = new FractalNoise(new SimplexNoise(42), 6, 0.6, 2.1, 0.02);
        for (int x = -100; x <= 100; x++) {
            for (int y = -100; y <= 100; y++) {
                assertTrue(Math.abs(noise.sample(x, y)) <= 1);
            }
        }
    }

    @Test
    void rejectsInvalidConfiguration() {
        NoiseGenerator source = (x, y) -> 0;
        assertThrows(NullPointerException.class, () -> new FractalNoise(null, 3, 0.5, 2, 1));
        for (int octaves : new int[] {0, 33}) {
            assertThrows(IllegalArgumentException.class, () -> new FractalNoise(source, octaves, 0.5, 2, 1));
        }
        for (double persistence : new double[] {-0.1, 1.1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> new FractalNoise(source, 3, persistence, 2, 1));
        }
        for (double lacunarity : new double[] {0, 0.5, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> new FractalNoise(source, 3, 0.5, lacunarity, 1));
        }
        for (double frequency : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> new FractalNoise(source, 3, 0.5, 2, frequency));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new FractalNoise(source, 32, 0.5, Double.MAX_VALUE, 1));
    }
}
