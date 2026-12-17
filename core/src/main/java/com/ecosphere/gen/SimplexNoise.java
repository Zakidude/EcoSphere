package com.ecosphere.gen;

import java.util.Objects;
import java.util.Random;

/** Demonstrates encapsulation and interface polymorphism with seeded 2D simplex noise. */
public final class SimplexNoise implements NoiseGenerator {
    private static final double SKEW = (Math.sqrt(3.0) - 1.0) / 2.0;
    private static final double UNSKEW = (3.0 - Math.sqrt(3.0)) / 6.0;
    private static final int[][] GRADIENTS = {
        {1, 1}, {-1, 1}, {1, -1}, {-1, -1}, {1, 0}, {-1, 0},
        {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0, 1}, {0, -1}
    };
    private final int[] permutation = new int[512];

    public SimplexNoise(long seed) {
        this(new Random(seed));
    }

    /** Consumes the injected random source only during construction. */
    public SimplexNoise(Random random) {
        Objects.requireNonNull(random, "random");
        int[] values = new int[256];
        for (int i = 0; i < values.length; i++) {
            values[i] = i;
        }
        for (int i = 255; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int swap = values[i];
            values[i] = values[j];
            values[j] = swap;
        }
        for (int i = 0; i < permutation.length; i++) {
            permutation[i] = values[i & 255];
        }
    }

    @Override
    public double sample(double x, double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Noise coordinates must be finite");
        }
        double skew = (x + y) * SKEW;
        double cellX = Math.floor(x + skew);
        double cellY = Math.floor(y + skew);
        double unskew = (cellX + cellY) * UNSKEW;
        double x0 = x - (cellX - unskew);
        double y0 = y - (cellY - unskew);
        int stepX = x0 > y0 ? 1 : 0;
        int stepY = 1 - stepX;
        double x1 = x0 - stepX + UNSKEW;
        double y1 = y0 - stepY + UNSKEW;
        double x2 = x0 - 1 + 2 * UNSKEW;
        double y2 = y0 - 1 + 2 * UNSKEW;
        int ix = permutationIndex(cellX);
        int iy = permutationIndex(cellY);
        double value = 70 * (corner(permutation[ix + permutation[iy]], x0, y0)
                + corner(permutation[ix + stepX + permutation[iy + stepY]], x1, y1)
                + corner(permutation[ix + 1 + permutation[iy + 1]], x2, y2));
        return Math.clamp(value, -1.0, 1.0);
    }

    /** Floor has already made the coordinate integral; avoid floating remainder in the normal world range. */
    private static int permutationIndex(double cell) {
        if (cell >= Integer.MIN_VALUE && cell <= Integer.MAX_VALUE) { return (int) cell & 255; }
        return (int) (cell % 256 + 256) & 255;
    }

    private static double corner(int hash, double x, double y) {
        double weight = 0.5 - x * x - y * y;
        if (weight <= 0) {
            return 0;
        }
        int[] gradient = GRADIENTS[hash % GRADIENTS.length];
        weight *= weight;
        return weight * weight * (gradient[0] * x + gradient[1] * y);
    }
}
