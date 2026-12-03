package com.ecosphere.sim;

/** Demonstrates immutable configuration of weather effects, timings and disaster balance. */
public record WeatherEffects(double grassGrowth, double animalSpeed, double animalDrain,
        double herbivoreDrain, double vision, double grassLoss) {
    private static final WeatherEffects CLEAR = new WeatherEffects(1,1,1,1,1,0);
    private static final WeatherEffects RAIN = new WeatherEffects(1.65,1,1,1,1,0);
    private static final WeatherEffects SNOW = new WeatherEffects(0,.65,1.25,1,1,0);
    private static final WeatherEffects DROUGHT = new WeatherEffects(0,1,1,1.35,1,.025);
    private static final WeatherEffects STORM = new WeatherEffects(.8,1,1,1,.55,0);
    private static final int REGION_SIZE = 256;
    private static final double PERIOD = 60;
    private static final double DROUGHT_DURATION = 60;
    private static final double BLIZZARD_DURATION = 45;
    private static final double FIRE_DURATION = 35;
    private static final double FIRE_INITIAL_RADIUS = 5;
    private static final double FIRE_SPREAD = 2;
    private static final double FIRE_FLEE_MARGIN = 14;
    private static final double FIRE_FLEE_FACTOR = 1.6;
    private static final double METEOR_RADIUS = 24;
    private static final double PLAGUE_FRACTION = .25;
    public WeatherEffects {
        for (double value : new double[]{grassGrowth,animalSpeed,animalDrain,herbivoreDrain,vision,grassLoss}) {
            if (!Double.isFinite(value) || value<0) throw new IllegalArgumentException("Invalid weather effect");
        }
    }
    public static WeatherEffects forType(WeatherType type) {
        return switch(type) { case CLEAR->CLEAR;case RAIN->RAIN;case SNOW->SNOW;case DROUGHT->DROUGHT;case STORM->STORM; };
    }
    public static int regionSize() { return REGION_SIZE; }
    public static double period() { return PERIOD; }
    public static double droughtDuration() { return DROUGHT_DURATION; }
    public static double blizzardDuration() { return BLIZZARD_DURATION; }
    public static double fireDuration() { return FIRE_DURATION; }
    public static double fireInitialRadius() { return FIRE_INITIAL_RADIUS; }
    public static double fireSpread() { return FIRE_SPREAD; }
    public static double fireFleeMargin() { return FIRE_FLEE_MARGIN; }
    public static double fireFleeFactor() { return FIRE_FLEE_FACTOR; }
    public static double meteorRadius() { return METEOR_RADIUS; }
    public static double plagueFraction() { return PLAGUE_FRACTION; }
}
