package com.ecosphere.sim;
/** Demonstrates immutable configuration of seasonal State modifiers and nutrient-cycle balance. */
public record SeasonEffects(double growth,double births,double thirst,double decay,double drain,double appetite,double treeSeeds) {
    private static final SeasonEffects[] EFFECTS={new SeasonEffects(1.25,1.15,1,1,1,1,1),new SeasonEffects(1,1,1.2,1.35,1,1,1),new SeasonEffects(.9,1,1,1,1,1.1,2),new SeasonEffects(0,.5,1,.65,1.15,1,.5)};
    public static int daysPerSeason() { return 3; }
    public static double daySeconds() { return 120; }
    public static int carcassCap() { return 256; }
    public static double carcassSeconds() { return 150; }
    public static double energyPerSize() { return 30; }
    public static double heatDecay() { return 1.5; }
    public static double nutrientSeconds() { return 120; }
    public static double nutrientRadius() { return 12; }
    public static double nutrientBoost() { return .2; }
    public static SeasonEffects forSeason(Season season) {
        return EFFECTS[season.ordinal()];
    }
}
