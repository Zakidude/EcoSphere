package com.ecosphere.behavior;
/** Demonstrates encapsulation through an immutable, bounded steering value. Direction length is at most one. */
public record Steering(double dx, double dy, double speedFactor) {
    public Steering {
        if (!Double.isFinite(dx) || !Double.isFinite(dy) || !Double.isFinite(speedFactor)
                || speedFactor < 0 || speedFactor > 2) { throw new IllegalArgumentException("Invalid steering"); }
        double length = Math.hypot(dx, dy);
        if (!Double.isFinite(length)) { throw new IllegalArgumentException("Invalid direction"); }
        if (length > 1) { dx /= length; dy /= length; }
    }
}
