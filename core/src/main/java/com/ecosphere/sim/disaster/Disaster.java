package com.ecosphere.sim.disaster;

import com.ecosphere.entity.LivingThing;
import com.ecosphere.sim.Simulation;
import com.ecosphere.sim.WeatherType;
import com.ecosphere.world.Biome;
import java.util.Optional;

/** Demonstrates a Command with a simulation-time lifecycle and read-only presentation metadata. */
public interface Disaster {
    /** Demonstrates type-safe presentation metadata independent of command names. */
    enum Kind { DROUGHT, BLIZZARD, WILDFIRE, PLAGUE, METEOR }
    default Disaster copyFor(Simulation receiver) { throw new IllegalStateException("Unsupported command copy"); }
    Kind kind();
    default com.ecosphere.sim.SaveData.DisasterData snapshot() { throw new IllegalStateException("Custom disaster cannot be saved"); }
    void start();
    void update(double dt);
    boolean isFinished();
    String name();
    Simulation simulation();
    default double x() { return 2048; }
    default double y() { return 2048; }
    default double radius() { return 0; }
    default Optional<WeatherType> weatherOverride(Biome biome) { return Optional.empty(); }
    default void steer(LivingThing entity) { }
}
