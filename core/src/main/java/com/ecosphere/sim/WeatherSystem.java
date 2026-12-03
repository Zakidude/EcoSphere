package com.ecosphere.sim;

import com.ecosphere.world.Biome;
import java.util.Objects;
import java.util.Random;

/** Demonstrates enum-based State selection from seeded regional clocks without query-order randomness. */
public final class WeatherSystem {
    private static final double GRASS_RAIN = .30;
    private static final double GRASS_DROUGHT = .38;
    private static final double GRASS_STORM = .45;
    private static final double FOREST_RAIN = .35;
    private static final double FOREST_STORM = .42;
    private static final double DESERT_DROUGHT = .35;
    private static final double COLD_SNOW = .50;
    private static final double COLD_STORM = .55;
    private final long seed;
    private double time;
    private WeatherType forced;
    public WeatherSystem(Random random) { seed=Objects.requireNonNull(random).nextLong(); }
    /** Simulation synchronizes its singleton clock before calling this method. */
    public void update(WorldClock clock) { time=Objects.requireNonNull(clock).time(); }
    private WeatherSystem(SaveData.WeatherData data) {
        if(!Double.isFinite(data.time())||data.time()<0)throw new IllegalArgumentException("Invalid weather time");
        seed=data.seed();time=data.time();forced=data.forced();
    }
    public SaveData.WeatherData snapshot() { return new SaveData.WeatherData(seed,time,forced); }
    public static WeatherSystem restore(SaveData.WeatherData data) { return new WeatherSystem(data); }
    public void force(WeatherType type) { forced=type; }
    public java.util.Optional<WeatherType> forced() { return java.util.Optional.ofNullable(forced); }
    public WeatherType at(double x,double y,Biome biome) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) throw new IllegalArgumentException("Invalid weather position");
        Objects.requireNonNull(biome);
        if (forced!=null) return forced;
        long cx=(long)Math.floor(x/WeatherEffects.regionSize()),cy=(long)Math.floor(y/WeatherEffects.regionSize());
        long regional=mix(seed ^ mix(cx) ^ Long.rotateLeft(mix(cy),27));
        // Regional offsets prevent every front changing simultaneously. Querying consumes no RNG.
        double phase=(regional>>>11)*0x1.0p-53*WeatherEffects.period();
        long epoch=(long)Math.floor((time+phase)/WeatherEffects.period());
        double roll=(mix(regional ^ mix(epoch) ^ mix(biome.ordinal()+1L))>>>11)*0x1.0p-53;
        return switch(biome) {
            case GRASSLAND -> roll<GRASS_RAIN ? WeatherType.RAIN : roll<GRASS_DROUGHT ? WeatherType.DROUGHT : roll<GRASS_STORM ? WeatherType.STORM : WeatherType.CLEAR;
            case FOREST -> roll<FOREST_RAIN ? WeatherType.RAIN : roll<FOREST_STORM ? WeatherType.STORM : WeatherType.CLEAR;
            case DESERT -> roll<DESERT_DROUGHT ? WeatherType.DROUGHT : WeatherType.CLEAR;
            case TUNDRA, SNOW -> roll<COLD_SNOW ? WeatherType.SNOW : roll<COLD_STORM ? WeatherType.STORM : WeatherType.CLEAR;
            default -> WeatherType.CLEAR;
        };
    }
    private static long mix(long v) { v=(v^(v>>>30))*0xbf58476d1ce4e5b9L;v=(v^(v>>>27))*0x94d049bb133111ebL;return v^(v>>>31); }
}
