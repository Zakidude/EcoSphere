package com.ecosphere.sim;

/** Demonstrates the Singleton pattern for the active world's simulation time, never wall-clock time. */
public final class WorldClock {
    private static final ThreadLocal<WorldClock> INSTANCE = ThreadLocal.withInitial(WorldClock::new);
    private static final double DAY_SECONDS = 120;
    private double time;
    private WorldClock() { }
    public static WorldClock getInstance() { return INSTANCE.get(); }
    public double time() { return time; }
    public long dayCount() { return (long) Math.floor(time / DAY_SECONDS) + 1; }
    public double dayFraction() { return (time % DAY_SECONDS) / DAY_SECONDS; }
    public boolean isDay() { return dayFraction() < 0.5; }
    void setTime(double time) {
        if (!Double.isFinite(time) || time < 0) { throw new IllegalArgumentException("Invalid time"); }
        this.time = time;
    }
}
