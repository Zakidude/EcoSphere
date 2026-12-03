package com.ecosphere.world;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/** Demonstrates encapsulation by verifying pure minimap conversion and clamping contracts. */
class MinimapProjectionTest {
    @Test
    void convertsEdgesCenterAndRoundTripsAtDifferentResolutions() {
        MinimapProjection projection = new MinimapProjection(4096);
        for (double pixels : new double[] {1, 200, 256, 1024}) {
            assertEquals(0, projection.toPixel(0, pixels));
            assertEquals(pixels / 2, projection.toPixel(2048, pixels));
            assertEquals(pixels, projection.toPixel(4096, pixels));
            for (double tile : new double[] {0, 16, 100.5, 2048, 4095, 4096}) {
                assertEquals(tile, projection.toTile(projection.toPixel(tile, pixels), pixels), 1e-9);
            }
            assertEquals(0, projection.toTile(-10, pixels));
            assertEquals(4096, projection.toTile(pixels + 10, pixels));
            assertEquals(0, projection.toPixel(-100, pixels));
            assertEquals(pixels, projection.toPixel(5000, pixels));
        }
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> new MinimapProjection(0));
        assertThrows(IllegalArgumentException.class, () -> new MinimapProjection(Double.NaN));
        MinimapProjection projection = new MinimapProjection(4096);
        assertThrows(IllegalArgumentException.class, () -> projection.toPixel(0, 0));
        assertThrows(IllegalArgumentException.class, () -> projection.toTile(Double.NaN, 200));
        assertThrows(IllegalArgumentException.class, () -> projection.toPixel(1, Double.POSITIVE_INFINITY));
    }
}
