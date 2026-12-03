package com.ecosphere.view;

/** Demonstrates encapsulation with immutable, validated camera tuning values in seconds and tile units. */
public final class CameraSettings {
    private final float acceleration;
    private final float damping;
    private final float zoomSpeed;

    public CameraSettings() { this(1440f, 12f, 12f); }

    public CameraSettings(float acceleration, float damping, float zoomSpeed) {
        if (!Float.isFinite(acceleration) || acceleration <= 0 || !Float.isFinite(damping)
                || damping <= 0 || !Float.isFinite(zoomSpeed) || zoomSpeed <= 0) {
            throw new IllegalArgumentException("Camera tuning values must be positive and finite");
        }
        this.acceleration = acceleration;
        this.damping = damping;
        this.zoomSpeed = zoomSpeed;
    }

    public float acceleration() { return acceleration; }
    public float damping() { return damping; }
    public float zoomSpeed() { return zoomSpeed; }
}
