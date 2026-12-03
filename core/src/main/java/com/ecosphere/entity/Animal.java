package com.ecosphere.entity;

import com.ecosphere.species.SpeciesType;
import com.ecosphere.world.Biome;
import java.util.Set;
import java.util.Random;
import com.ecosphere.behavior.*;
import com.ecosphere.world.SpatialGrid;
import com.ecosphere.gen.TerrainGenerator;

/** Demonstrates inheritance and Movable polymorphism with shared metabolism and starvation. */
public abstract class Animal extends LivingThing implements Movable {
    private final double speed;
    private final double energyDrain;
    private BehaviorStrategy behavior = (self, perception, dt) -> new Steering(0, 0, 0);
    private Steering steering = new Steering(0, 0, 0);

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
    public abstract double visionRadius();
    protected abstract BehaviorStrategy defaultBehavior(Random random);
    @Override
    public final void configureBehavior(Random random) { setBehavior(defaultBehavior(random)); }
    public final void setBehavior(BehaviorStrategy behavior) {
        this.behavior = java.util.Objects.requireNonNull(behavior);
        steering = new Steering(0, 0, 0);
    }
    @Override
    public final void prepareMovement(SpatialGrid grid, double dt) {
        if (!isAlive()) { steering = new Steering(0, 0, 0); return; }
        Steering result = behavior.decide(this, new Perception(this, grid), dt);
        steering = result == null ? new Steering(0, 0, 0) : result;
    }
    @Override
    public final void applyMovement(TerrainGenerator terrain, double dt) {
        nonnegative(dt);
        if (!isAlive()) { return; }
        double dx = steering.dx() * speed * steering.speedFactor() * dt;
        double dy = steering.dy() * speed * steering.speedFactor() * dt;
        int segments = Math.max(1, (int) Math.ceil(Math.hypot(dx, dy) / 0.25));
        dx /= segments; dy /= segments;
        for (int i = 0; i < segments; i++) {
            double x = Math.clamp(x() + dx, 0, Math.nextDown(4096.0));
            double y = Math.clamp(y() + dy, 0, Math.nextDown(4096.0));
            if (walkable(terrain, x, y)) { moveTo(x, y); }
            else {
                if (walkable(terrain, x, y())) { moveTo(x, y()); }
                if (walkable(terrain, x(), y)) { moveTo(x(), y); }
            }
        }
    }
    private static boolean walkable(TerrainGenerator terrain, double x, double y) {
        Biome biome = terrain.tileAt((int) Math.floor(x), (int) Math.floor(y)).biome();
        return biome != Biome.OCEAN && biome != Biome.MOUNTAIN;
    }
}
