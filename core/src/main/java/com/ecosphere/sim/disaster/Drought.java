package com.ecosphere.sim.disaster;
import com.ecosphere.sim.*;
import com.ecosphere.world.Biome;
import java.util.Optional;
/** Demonstrates a weather-override Command composed with the normal weather State. */
public final class Drought extends TimedDisaster {
    @Override public Disaster copyFor(Simulation receiver) { return new Drought(receiver,duration()); }
    @Override public Kind kind() { return Kind.DROUGHT; }
    public Drought(Simulation sim) { this(sim,WeatherEffects.droughtDuration()); }
    public Drought(Simulation sim,double duration) { super(sim,duration); }
    @Override public String name() { return "Drought"; }
    @Override public Optional<WeatherType> weatherOverride(Biome biome) {
        return biome==Biome.GRASSLAND || biome==Biome.DESERT ? Optional.of(WeatherType.DROUGHT) : Optional.empty();
    }
}
