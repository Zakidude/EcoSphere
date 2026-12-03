package com.ecosphere.world;

/** Demonstrates encapsulation of pure, clamped world-to-minimap coordinate conversions (both Y-up). */
public final class MinimapProjection {
    private final double worldSize;

    public MinimapProjection(double worldSize) {
        if (!Double.isFinite(worldSize) || worldSize <= 0) {
            throw new IllegalArgumentException("World size must be positive and finite");
        }
        this.worldSize = worldSize;
    }

    /** Maps a world coordinate to a continuous minimap pixel offset, including both edges. */
    public double toPixel(double tile, double pixelSize) {
        validate(tile, pixelSize);
        return Math.clamp(tile, 0, worldSize) / worldSize * pixelSize;
    }

    public double toTile(double pixel, double pixelSize) {
        validate(pixel, pixelSize);
        return Math.clamp(pixel, 0, pixelSize) / pixelSize * worldSize;
    }

    private static void validate(double value, double pixelSize) {
        if (!Double.isFinite(value) || !Double.isFinite(pixelSize) || pixelSize <= 0) {
            throw new IllegalArgumentException("Coordinate must be finite and pixel size positive and finite");
        }
    }
}
