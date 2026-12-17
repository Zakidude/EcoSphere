package com.ecosphere.gen;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Demonstrates interface polymorphism while testing seeded noise invariants. */
class SimplexNoiseTest {
    @Test
    void optimizedIndexingPreservesThePreOptimizationNoiseFingerprint() {
        // Golden digest captured from the 12E binary, covering negative cells and the wide-coordinate fallback.
        var noise = new SimplexNoise(42);
        var coordinates = new Random(1234);
        long fingerprint = 1;
        for (int i = 0; i < 10_000; i++) {
            double scale = i % 2 == 0 ? 300 : 1e12;
            double value = noise.sample((coordinates.nextDouble() - .5) * scale,
                    (coordinates.nextDouble() - .5) * scale);
            fingerprint = 31 * fingerprint + Double.doubleToLongBits(value);
        }
        assertEquals(3014720980691858789L, fingerprint);
    }

    @Test
    void deterministicBoundedAndSeedSensitive() {
        NoiseGenerator first = new SimplexNoise(42L);
        NoiseGenerator same = new SimplexNoise(new Random(42L));
        NoiseGenerator different = new SimplexNoise(43L);
        int differences = 0;
        for (int x = -120; x <= 120; x++) {
            for (int y = -120; y <= 120; y++) {
                double a = x * 0.071;
                double b = y * 0.093;
                double value = first.sample(a, b);
                assertTrue(value >= -1 && value <= 1);
                assertEquals(value, same.sample(a, b));
                if (value != different.sample(a, b)) { differences++; }
            }
        }
        assertTrue(differences > 50_000);
        for (double x : new double[] {Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            assertTrue(Math.abs(first.sample(x, -x)) <= 1);
        }
    }

    @Test
    void locallyContinuousAndRejectsNonfiniteCoordinates() {
        NoiseGenerator noise = new SimplexNoise(42);
        assertEquals(noise.sample(-1.3, 2.7), noise.sample(-1.3 + 1e-7, 2.7), 1e-5);
        assertThrows(IllegalArgumentException.class, () -> noise.sample(Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> noise.sample(0, Double.POSITIVE_INFINITY));
        assertThrows(NullPointerException.class, () -> new SimplexNoise(null));
    }
}
