package com.ecosphere.entity;
/** Demonstrates abstraction of movement without a graphics dependency. */
public interface Movable {
    double x();
    double y();
    double speed();
    void moveTo(double x, double y);
}
