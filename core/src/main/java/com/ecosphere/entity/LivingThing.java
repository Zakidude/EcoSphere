package com.ecosphere.entity;

import com.ecosphere.species.SpeciesType;
import com.ecosphere.world.Biome;
import java.util.Objects;
import java.util.Set;

/** Demonstrates encapsulation and inheritance through the Template Method lifecycle. */
public abstract class LivingThing {
    private final long id;
    private double x;
    private double y;
    private double previousX;
    private double previousY;
    private double age;
    private double energy;
    private final double maxAge;
    private final double maxEnergy;
    private boolean alive = true;
    private final double size;
    private final int color;
    private final SpeciesType species;
    private final Set<Biome> habitat;

    protected LivingThing(long id, double x, double y, double maxAge, double maxEnergy,
                          double initialEnergy, double size, int color, SpeciesType species, Set<Biome> habitat) {
        if (id <= 0 || !Double.isFinite(maxAge) || maxAge <= 0 || !Double.isFinite(maxEnergy)
                || maxEnergy <= 0 || !Double.isFinite(size) || size <= 0 || color < 0 || color > 0xffffff) {
            throw new IllegalArgumentException("Invalid entity stats or ID");
        }
        nonnegative(initialEnergy);
        if (initialEnergy > maxEnergy) { throw new IllegalArgumentException("Initial energy exceeds maximum"); }
        this.id = id;
        setPosition(x, y);
        previousX = x;
        previousY = y;
        this.maxAge = maxAge;
        this.maxEnergy = maxEnergy;
        this.energy = initialEnergy;
        this.size = size;
        this.color = color;
        this.species = Objects.requireNonNull(species);
        this.habitat = Set.copyOf(habitat);
        if (this.habitat.isEmpty()) { throw new IllegalArgumentException("Habitat cannot be empty"); }
    }

    /** Ages once, runs the subclass hook for the remaining lifespan, then enforces old-age death. */
    public final void update(double dt) {
        nonnegative(dt);
        if (!alive || dt == 0) { return; }
        double elapsed = Math.min(dt, maxAge - age);
        age = Math.min(maxAge, age + elapsed);
        onUpdate(elapsed);
        if (age >= maxAge) { die(); }
    }

    protected abstract void onUpdate(double dt);

    protected final void setPosition(double x, double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) { throw new IllegalArgumentException("Position must be finite"); }
        this.x = x;
        this.y = y;
    }

    public final void consumeEnergy(double amount) {
        nonnegative(amount);
        if (alive) {
            energy = Math.max(0, energy - amount);
            if (energy == 0) { onEnergyDepleted(); }
        }
    }

    protected void onEnergyDepleted() { }

    public final void gainEnergy(double amount) {
        nonnegative(amount);
        if (alive) { energy = Math.min(maxEnergy, energy + amount); }
    }

    public final void die() { alive = false; }
    protected static void nonnegative(double value) {
        if (!Double.isFinite(value) || value < 0) { throw new IllegalArgumentException("Value must be finite and nonnegative"); }
    }
    public final long id() { return id; }
    public final double x() { return x; }
    public final double y() { return y; }
    public final double age() { return age; }
    public final double energy() { return energy; }
    public final double maxAge() { return maxAge; }
    public final double maxEnergy() { return maxEnergy; }
    public final boolean isAlive() { return alive; }
    public final double size() { return size; }
    public final int color() { return color; }
    public final SpeciesType species() { return species; }
    public final Set<Biome> habitat() { return habitat; }
    public Set<SpeciesType> preyTypes() { return Set.of(); }
    public void configureBehavior(java.util.Random random) { }
    public void prepareMovement(com.ecosphere.world.SpatialGrid grid, double dt) { }
    public void applyMovement(com.ecosphere.gen.TerrainGenerator terrain, double dt) { }
    public final void beginTick() { previousX = x; previousY = y; }
    public final double interpolatedX(double alpha) { return previousX + (x - previousX) * Math.clamp(alpha, 0, 1); }
    public final double interpolatedY(double alpha) { return previousY + (y - previousY) * Math.clamp(alpha, 0, 1); }
}
