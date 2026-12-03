package com.ecosphere.gen;

/** Demonstrates abstraction: a deterministic, two-dimensional scalar noise source. */
@FunctionalInterface
public interface NoiseGenerator {
    /** Returns a value in [-1, 1] for finite coordinates. */
    double sample(double x, double y);
}
