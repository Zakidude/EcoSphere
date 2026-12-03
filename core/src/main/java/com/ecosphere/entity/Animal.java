package com.ecosphere.entity;

import com.ecosphere.species.SpeciesType;
import com.ecosphere.world.Biome;
import java.util.Set;
import java.util.Random;
import com.ecosphere.behavior.*;
import com.ecosphere.world.SpatialGrid;
import com.ecosphere.gen.TerrainGenerator;

/** Demonstrates inheritance and Movable polymorphism with shared metabolism and starvation. */
public abstract class Animal extends LivingThing implements Movable, Edible {
    private final ObstacleAvoidance avoidance=new ObstacleAvoidance(SteeringProcessor.identity());
    private final double speed;
    private final double energyDrain;
    private BehaviorStrategy behavior = (self, perception, dt) -> new Steering(0, 0, 0);
    private Steering steering = new Steering(0, 0, 0);

    private AnimalState state = AnimalState.WANDERING;
    private double actionRemaining;
    private LivingThing foodTarget;
    private Random actionRandom = new Random(0);
    protected Animal(long id,double x,double y,SpeciesType type) {
        this(id,x,y,type,com.ecosphere.species.SpeciesConfig.forType(type));
    }
    private Animal(long id,double x,double y,SpeciesType type,com.ecosphere.species.SpeciesConfig c) {
        super(id,x,y,c.maxAge(),c.maxEnergy(),c.maxEnergy(),c.size(),c.color(),type,c.habitat());
        speed=c.speed(); energyDrain=c.drain();
    }

    @Override
    protected final void onUpdate(double dt) {
        consumeEnergy(energyDrain * growthScale() * weatherEffects().animalDrain()
                * (diet()==DietType.PLANTS ? weatherEffects().herbivoreDrain() : 1) * dt);
        actionRemaining = Math.max(0, actionRemaining - dt);
        if (isAlive() && actionRemaining == 0 && (state==AnimalState.EATING || state==AnimalState.RESTING)) {
            state=AnimalState.WANDERING;
        }
    }

    @Override
    public final void moveTo(double x, double y) {
        if (isAlive()) { setPosition(x, y); }
    }
    @Override
    public final double speed() { return speed * growthScale() * weatherEffects().animalSpeed(); }
    public final double hunger() { return 1 - energy() / maxEnergy(); }
    @Override
    protected final void onEnergyDepleted() { die(DeathCause.STARVATION); }
    public final double energyDrain() { return energyDrain; }
    public abstract DietType diet();
    public final double visionRadius() { return config().vision() * growthScale() * weatherEffects().vision(); }
    /** Overrides this tick's steering for a hazard; the configured behavior remains swappable and intact. */
    @Override public final void fleeFrom(double x,double y) {
        if(!isAlive())return;
        double dx=x()-x,dy=y()-y,distance=Math.hypot(dx,dy);
        if(distance==0){dx=(id()%2==0 ? 1 : -1);dy=0;distance=1;}
        steering=new Steering(dx/distance,dy/distance,com.ecosphere.sim.WeatherEffects.fireFleeFactor());
        state=AnimalState.FLEEING;foodTarget=null;actionRemaining=0;
    }
    @Override public final Set<SpeciesType> preyTypes() { return config().preyTypes(); }
    public final boolean isHungry() { return energy() < maxEnergy() * config().hungerThreshold(); }
    public final AnimalState getState() { return isAlive() ? state : AnimalState.DEAD; }
    public final void transitionTo(AnimalState next) {
        java.util.Objects.requireNonNull(next);
        if (next==AnimalState.DEAD && isAlive()) { throw new IllegalArgumentException("Use die with a cause"); }
        if (isAlive() && actionRemaining==0) { state=next; }
    }
    public final long navigationTargetId() { return foodTarget!=null && foodTarget.isAlive() ? foodTarget.id() : 0; }
    public final double navigationTargetDistance() { return foodTarget==null ? 0 : Math.hypot(x()-foodTarget.x(),y()-foodTarget.y()); }
    public final boolean ignoresTarget(long id) { return avoidance.ignores(id); }
    public final void restAtObstacle(double duration) { nonnegative(duration);duration=Math.min(duration,config().restDuration());if(isAlive()){state=AnimalState.RESTING;actionRemaining=duration;foodTarget=null;} }
    public final void pursueFood(LivingThing target) {
        if (target != null && (!target.isAlive() || !preyTypes().contains(target.species()))) {
            throw new IllegalArgumentException("Invalid food target");
        }
        foodTarget=target;
        if (target!=null) { transitionTo(AnimalState.HUNTING); }
    }
    @Override public final java.util.Optional<Edible> edible() { return java.util.Optional.of(this); }
    @Override public final double energyValue() { return isAlive() ? maxEnergy()*config().foodYield() : 0; }
    @Override public final void beEaten() { die(DeathCause.EATEN); }
    @Override protected final void onDeath() { state=AnimalState.DEAD; actionRemaining=0; foodTarget=null; }
    @Override public final void resolveActions(SpatialGrid grid,com.ecosphere.event.EventBus events,double time) {
        if (!isAlive() || actionRemaining>0 || state==AnimalState.FLEEING || !isHungry() || foodTarget==null
                || !foodTarget.isAlive() || !preyTypes().contains(foodTarget.species())) { return; }
        double range=(size()+foodTarget.size())/2+config().interactionPadding();
        if (Math.hypot(x()-foodTarget.x(),y()-foodTarget.y())>range) { return; }
        Edible edible=foodTarget.edible().orElse(null);
        if (edible==null || edible.energyValue()<=0) { return; }
        if (diet()==DietType.ANIMALS && actionRandom.nextDouble()>=config().catchChance()) {
            consumeEnergy(config().failedHuntCost());
            if (isAlive()) { state=AnimalState.RESTING; actionRemaining=config().restDuration(); }
            foodTarget=null; return;
        }
        double gain=edible.energyValue();
        edible.beEaten(); gainEnergy(gain);
        events.publish(new com.ecosphere.event.SimEvent(com.ecosphere.event.SimEvent.Type.ATE,time,id(),species(),null,foodTarget.id()));
        foodTarget=null; state=AnimalState.EATING; actionRemaining=config().eatingDuration();
    }
    @Override protected final com.ecosphere.sim.SaveData.AnimalData presentationAnimalSnapshot() {
        return new com.ecosphere.sim.SaveData.AnimalData(getState(),actionRemaining,0,steering,com.ecosphere.sim.RandomState.initial(),com.ecosphere.sim.SaveData.BehaviorData.simple("HUNT"),avoidance.snapshot());
    }
    @Override protected final com.ecosphere.sim.SaveData.AnimalData animalSnapshot() {
        return new com.ecosphere.sim.SaveData.AnimalData(getState(),actionRemaining,
                foodTarget!=null && foodTarget.isAlive() ? foodTarget.id() : 0,steering,
                com.ecosphere.sim.RandomState.capture(actionRandom),behavior.snapshot(),avoidance.snapshot());
    }
    @Override protected final void restoreAnimal(com.ecosphere.sim.SaveData.AnimalData data,java.util.Map<Long,LivingThing> entities) {
        java.util.Objects.requireNonNull(data,"Missing animal state");nonnegative(data.actionRemaining());
        if(data.state()==null || (data.state()==AnimalState.DEAD)==isAlive() || data.actionRemaining()>Math.max(config().eatingDuration(),config().restDuration()))throw new IllegalArgumentException("Invalid animal action");
        avoidance.restore(data.avoidance());
        setBehavior(BehaviorStrategy.restore(data.behavior()));steering=java.util.Objects.requireNonNull(data.steering());
        actionRandom=com.ecosphere.sim.RandomState.restore(data.randomState());state=data.state();actionRemaining=data.actionRemaining();
        foodTarget=entities.get(data.foodTargetId());
        if(data.foodTargetId()!=0 && (foodTarget==null || !preyTypes().contains(foodTarget.species())))throw new IllegalArgumentException("Invalid food target");
    }
    protected abstract BehaviorStrategy defaultBehavior(Random random);
    @Override
    public final void configureBehavior(Random random) { actionRandom=new Random(random.nextLong()); setBehavior(defaultBehavior(random)); }
    public final void setBehavior(BehaviorStrategy behavior) {
        this.behavior = java.util.Objects.requireNonNull(behavior);
        steering = new Steering(0, 0, 0);
    }
    @Override
    public final void prepareMovement(SpatialGrid grid, double dt) {
        if (!isAlive()) { steering = new Steering(0, 0, 0); return; }
        foodTarget=null;
        if (actionRemaining>0) { steering=new Steering(0,0,0); return; }
        state=AnimalState.WANDERING;
        Steering result = behavior.decide(this, new Perception(this, grid), dt);
        steering = result == null ? new Steering(0, 0, 0) : result;
    }
    @Override
    public final void applyMovement(TerrainGenerator terrain, double dt) {
        nonnegative(dt);
        if (!isAlive()) { return; }
        steering=avoidance.apply(this,terrain,steering,dt);
        double dx = steering.dx() * speed() * steering.speedFactor() * dt;
        double dy = steering.dy() * speed() * steering.speedFactor() * dt;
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
