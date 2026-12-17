package com.ecosphere.behavior;
/** Demonstrates encapsulation of food-scarcity migration tuning, independent of rendering/camera. */
public final class MigrationConfig {
    private MigrationConfig() { }
    public static double energyFraction() { return .65; }
    public static double missingFoodSeconds() { return 8; }
    public static double searchRadius() { return 384; }
    public static double travelSeconds() { return 45; }
    public static double arrivalRadius() { return 5; }
    public static int habitatProbes() { return 24; }
    public static int retryStaggerTicks() { return 20; }
    public static double tickSeconds() { return .05; }
}
