package com.ecosphere.sim;

/** Demonstrates a closed vocabulary of regional weather states. */
public enum WeatherType {
    CLEAR, RAIN, SNOW, DROUGHT, STORM;
    /** Each enum State supplies its configured behavior without entity-side type switching. */
    public WeatherEffects effects() { return WeatherEffects.forType(this); }
}
