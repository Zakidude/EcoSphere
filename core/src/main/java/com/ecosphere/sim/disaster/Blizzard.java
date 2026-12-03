package com.ecosphere.sim.disaster;
import com.ecosphere.sim.*;
import com.ecosphere.world.Biome;
import java.util.Optional;
/** Demonstrates polymorphic weather override for a temporary all-land blizzard Command. */
public final class Blizzard extends TimedDisaster {
    @Override public Disaster copyFor(Simulation receiver) { return new Blizzard(receiver,duration()); }
    @Override public Kind kind() { return Kind.BLIZZARD; }
    public Blizzard(Simulation sim) { this(sim,WeatherEffects.blizzardDuration()); }
    public Blizzard(Simulation sim,double duration) { super(sim,duration); }
    @Override public String name() { return "Blizzard"; }
    @Override public Optional<WeatherType> weatherOverride(Biome biome) {
        return biome==Biome.OCEAN ? Optional.empty() : Optional.of(WeatherType.SNOW);
    }
}
