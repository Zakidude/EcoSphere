package com.ecosphere.sim;
/** Demonstrates State derived solely from the saved simulation clock, without a second random stream. */
public final class SeasonSystem {
    private static final Season[] SEASONS=Season.values();
    public Season at(double time) { if(!Double.isFinite(time)||time<0)throw new IllegalArgumentException("Invalid season time");return SEASONS[(int)((long)(time/(SeasonEffects.daysPerSeason()*SeasonEffects.daySeconds()))%SEASONS.length)]; }
    public Season current() { return at(WorldClock.getInstance().time()); }
    public SeasonEffects effects() { return SeasonEffects.forSeason(current()); }
}
