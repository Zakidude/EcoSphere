package com.ecosphere.entity;

import com.ecosphere.species.SpeciesType;
import com.ecosphere.world.Biome;
import java.util.Set;

/** Demonstrates inheritance and Movable polymorphism with shared metabolism and starvation. */
public abstract class Animal extends LivingThing implements Movable {
    private final double speed;
    private final double energyDrain;

    protected Animal(long id, double x, double y, double speed, double maxAge, double maxEnergy,
                     double energyDrain, double size, int color, SpeciesType type, Set<Biome> habitat) {
        super(id, x, y, maxAge, maxEnergy, maxEnergy, size, color, type, habitat);
        nonnegative(speed);
        nonnegative(energyDrain);
        this.speed = speed;
        this.energyDrain = energyDrain;
    }

    @Override
    protected final void onUpdate(double dt) {
        consumeEnergy(energyDrain * dt);
        if (energy() == 0) { die(); }
    }

    @Override
    public final void moveTo(double x, double y) {
        if (isAlive()) { setPosition(x, y); }
    }
    @Override
    public final double speed() { return speed; }
    public final double hunger() { return 1 - energy() / maxEnergy(); }
    @Override
    protected final void onEnergyDepleted() { die(); }
    public final double energyDrain() { return energyDrain; }
    public abstract DietType diet();
}
