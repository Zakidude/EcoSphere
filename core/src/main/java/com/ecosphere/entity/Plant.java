package com.ecosphere.entity;

import com.ecosphere.species.SpeciesType;
import com.ecosphere.world.Biome;
import java.util.Set;

/** Demonstrates inheritance and Edible polymorphism with stationary, gradual energy growth. */
public abstract class Plant extends LivingThing implements Edible {
    private final double growthRate;
    protected Plant(long id, double x, double y, double maxAge, double maxEnergy, double growthRate,
                    double size, int color, SpeciesType type, Set<Biome> habitat) {
        super(id, x, y, maxAge, maxEnergy, maxEnergy * 0.3, size, color, type, habitat);
        nonnegative(growthRate);
        this.growthRate = growthRate;
    }
    @Override
    protected final void onUpdate(double dt) { gainEnergy(growthRate * dt); }
    @Override
    public final double energyValue() { return isAlive() ? energy() : 0; }
    @Override
    public final void beEaten() { die(); }
    public final double growthRate() { return growthRate; }
}
