package com.ecosphere.entity;

import com.ecosphere.species.SpeciesType;
import com.ecosphere.world.Biome;
import java.util.Objects;
import java.util.Set;

/** Demonstrates encapsulation and inheritance through the Template Method lifecycle. */
public abstract class LivingThing implements Reproducible {
    private final com.ecosphere.species.SpeciesConfig config;
    private DeathCause deathCause;
    private com.ecosphere.sim.WeatherType weatherType=com.ecosphere.sim.WeatherType.CLEAR;
    private com.ecosphere.sim.WeatherEffects weather = com.ecosphere.sim.WeatherType.CLEAR.effects();
    private boolean baby;
    private double reproductionCooldown;
    private java.util.function.Supplier<LivingThing> offspringFactory;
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
        config = com.ecosphere.species.SpeciesConfig.forType(species);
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
        reproductionCooldown = Math.max(0, reproductionCooldown - elapsed);
        onUpdate(elapsed);
        if (age >= maxAge) { die(DeathCause.OLD_AGE); }
    }

    /** Originator creates a Memento without exposing mutable fields or reproduction callbacks. */
    public final com.ecosphere.sim.SaveData.EntityData snapshot() {
        return new com.ecosphere.sim.SaveData.EntityData(species,id,x,y,previousX,previousY,age,energy,baby,
                reproductionCooldown,alive,deathCause,weatherType,animalSnapshot());
    }
    /** Display-only memento omits causal random/strategy internals; never used for saving the owner. */
    public final com.ecosphere.sim.SaveData.EntityData presentationSnapshot() {
        return new com.ecosphere.sim.SaveData.EntityData(species,id,x,y,previousX,previousY,age,energy,baby,reproductionCooldown,alive,deathCause,weatherType,presentationAnimalSnapshot());
    }
    protected com.ecosphere.sim.SaveData.AnimalData presentationAnimalSnapshot() { return null; }
    protected com.ecosphere.sim.SaveData.AnimalData animalSnapshot() { return null; }
    protected void restoreAnimal(com.ecosphere.sim.SaveData.AnimalData data,java.util.Map<Long,LivingThing> entities) {
        if(data!=null)throw new IllegalArgumentException("Plant cannot have animal state");
    }
    /** Guarded restoration is separate from update(), so loading never ages, feeds or reproduces an entity. */
    public final void restore(com.ecosphere.sim.SaveData.EntityData data,java.util.Map<Long,LivingThing> entities) {
        if(data.id()!=id || data.species()!=species)throw new IllegalArgumentException("Entity identity mismatch");
        for(double value:new double[]{data.x(),data.y(),data.previousX(),data.previousY()})
            if(!Double.isFinite(value)||value<0||value>=4096)throw new IllegalArgumentException("Entity position outside world");
        nonnegative(data.age());nonnegative(data.energy());nonnegative(data.reproductionCooldown());
        // Existing juveniles can temporarily hold their initial energy above the scaled adult capacity.
        if(data.age()>maxAge || data.energy()>maxEnergy || data.reproductionCooldown()>config.cooldown()
                || data.alive()==(data.deathCause()!=null) || (data.alive() && data.age()>=maxAge))throw new IllegalArgumentException("Invalid entity lifecycle");
        x=data.x();y=data.y();previousX=data.previousX();previousY=data.previousY();age=data.age();energy=data.energy();
        baby=data.baby();reproductionCooldown=data.reproductionCooldown();alive=data.alive();deathCause=data.deathCause();
        applyWeather(data.weather());restoreAnimal(data.animal(),entities);
    }
    protected abstract void onUpdate(double dt);
    /** Simulation supplies one regional environment before lifecycle and movement updates. */
    public final void applyWeather(com.ecosphere.sim.WeatherType type) { weatherType=Objects.requireNonNull(type);weather=type.effects(); }
    protected final com.ecosphere.sim.WeatherEffects weatherEffects() { return weather; }
    /** Default hazard response; stationary plants specialize this without type dispatch. */
    public void exposeToFire() { }
    public void fleeFrom(double x,double y) { }
    public boolean environmentAllowsReproduction() { return true; }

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
        if (alive) { energy = Math.min(maxEnergy(), energy + amount); }
    }

    public final void die() { die(DeathCause.OLD_AGE); }
    public final void die(DeathCause cause) {
        Objects.requireNonNull(cause);
        if (alive) { alive = false; deathCause = cause; onDeath(); }
    }
    protected void onDeath() { }
    public final DeathCause deathCause() { return deathCause; }
    public final com.ecosphere.species.SpeciesConfig config() { return config; }
    public final boolean isBaby() { return baby && age < config.maturityAge(); }
    protected final double growthScale() {
        return isBaby() ? config.babyScale() + (1-config.babyScale()) * age/config.maturityAge() : 1;
    }
    public final void initializeBaby() {
        if (age != 0 || baby || !alive) { throw new IllegalStateException("Only newborns can be initialized"); }
        baby = true; energy = maxEnergy() * config.babyEnergyFraction();
    }
    public final void configureReproduction(java.util.function.Supplier<LivingThing> factory) {
        offspringFactory = Objects.requireNonNull(factory);
    }
    @Override public boolean canReproduce() {
        return alive && offspringFactory != null && age >= config.maturityAge()
                && reproductionCooldown <= 1e-9 && energy >= maxEnergy() * config.reproductionThreshold()
                && energy > config.reproductionCost();
    }
    @Override public LivingThing reproduce() {
        if (!canReproduce()) { throw new IllegalStateException("Reproduction conditions not met"); }
        LivingThing offspring = offspringFactory.get();
        if (offspring != null) { if (!offspring.isBaby()) { offspring.initializeBaby(); } consumeEnergy(config.reproductionCost()); }
        deferReproduction();
        return offspring;
    }
    public final void deferReproduction() { reproductionCooldown = config.cooldown(); }
    public java.util.Optional<Edible> edible() { return java.util.Optional.empty(); }
    public void resolveActions(com.ecosphere.world.SpatialGrid grid, com.ecosphere.event.EventBus events, double time) { }

    protected static void nonnegative(double value) {
        if (!Double.isFinite(value) || value < 0) { throw new IllegalArgumentException("Value must be finite and nonnegative"); }
    }
    public final long id() { return id; }
    public final double x() { return x; }
    public final double y() { return y; }
    public final double age() { return age; }
    public final double energy() { return energy; }
    public final double maxAge() { return maxAge; }
    public final double maxEnergy() { return maxEnergy * growthScale(); }
    public final boolean isAlive() { return alive; }
    public final double size() { return size * growthScale(); }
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
