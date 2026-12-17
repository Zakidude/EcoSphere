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
    private final com.ecosphere.species.SpeciesConfig.Needs needs;
    private com.ecosphere.world.WaterLookup water;
    private com.ecosphere.sim.CarcassSystem carcasses;
    private Carcass deathBody,scavengeTarget;
    private java.util.function.Function<Animal,Carcass> deathHandler;
    public final void configureCarcasses(com.ecosphere.sim.CarcassSystem system){carcasses=system;deathHandler=system::leave;}
    public final com.ecosphere.sim.CarcassSystem carcasses(){return carcasses;}
    public final boolean scavenges(){return diet()==DietType.ANIMALS;}
    public final void pursueCarcass(Carcass c){scavengeTarget=c;transitionTo(AnimalState.HUNTING);}
    private Herd herd;
    private double thirst,dehydrationSeconds,waterX,waterY,waterRetry;
    private boolean hasWaterTarget;
    private AnimalState decisionState=AnimalState.WANDERING;
    public final com.ecosphere.species.SpeciesConfig.Needs needs() { return needs; }
    public final double thirst() { return thirst; }
    public final Herd herd() { return herd; }
    final void joinGroup(Herd group) { herd=group; }
    public final double headingX() { return steering.dx()*steering.speedFactor(); }
    public final double headingY() { return steering.dy()*steering.speedFactor(); }
    public final boolean wasDrinking() { return decisionState==AnimalState.DRINKING; }
    @Override public final java.util.Optional<Animal> animal() { return java.util.Optional.of(this); }
    @Override public final void configureWaterLookup(com.ecosphere.world.WaterLookup lookup) { water=java.util.Objects.requireNonNull(lookup); }
    public final java.util.Optional<com.ecosphere.world.WaterLookup.Shore> waterDestination() {
        if(water==null)return java.util.Optional.empty();
        if(!hasWaterTarget && waterRetry==0) {
            var found=water.nearest(x(),y(),needs.waterSearchRadius());waterRetry=needs.waterRetrySeconds();
            if(found.isPresent()){hasWaterTarget=true;waterX=found.get().x();waterY=found.get().y();}
        }
        return hasWaterTarget?java.util.Optional.of(new com.ecosphere.world.WaterLookup.Shore(waterX,waterY)):java.util.Optional.empty();
    }
    public final boolean atWaterDestination() { return hasWaterTarget && (int)x()==(int)waterX && (int)y()==(int)waterY; }
    private com.ecosphere.sim.SaveData.NeedData needSnapshot() { return new com.ecosphere.sim.SaveData.NeedData(thirst,dehydrationSeconds,hasWaterTarget,waterX,waterY,waterRetry); }
    private TerrainGenerator navigationTerrain;
    @Override public final void configureTerrain(TerrainGenerator terrain) { navigationTerrain=java.util.Objects.requireNonNull(terrain); }
    public final TerrainGenerator navigationTerrain() { return navigationTerrain; }
    protected double droughtDrainMultiplier() { return weatherEffects().herbivoreDrain(); }
    private final double speed;
    private final double energyDrain;
    private Perception preparedPerception,perceptionCache;
    @Override public final void preparePerception(SpatialGrid grid) { if(perceptionCache==null)perceptionCache=new Perception(this,grid);else perceptionCache.refresh(this,grid);preparedPerception=perceptionCache; }
    final Perception preparedPerception() { return preparedPerception; }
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
        needs=com.ecosphere.species.SpeciesConfig.needsFor(type);thirst=needs.initialThirst(id);
        speed=c.speed(); energyDrain=c.drain();
    }

    @Override
    protected final void onUpdate(double dt) {
        waterRetry=Math.max(0,waterRetry-dt);
        boolean desert=navigationTerrain!=null && navigationTerrain.tileAt((int)x(),(int)y()).biome()==Biome.DESERT;
        if(state==AnimalState.DRINKING)thirst=Math.max(0,thirst-needs.drinkRate()*dt);
        else thirst=Math.min(1,thirst+needs.thirstRate()*seasonEffects().thirst()*(desert?needs.desertMultiplier():1)*(weatherEffects().herbivoreDrain()>1?needs.droughtMultiplier():1)*dt);
        if(thirst==0){hasWaterTarget=false;dehydrationSeconds=0;}
        dehydrationSeconds=thirst>=1?dehydrationSeconds+dt:0;
        if(dehydrationSeconds>=needs.dehydrationGrace()){die(DeathCause.DEHYDRATION);return;}
        consumeEnergy(energyDrain * seasonEffects().drain() * (state==AnimalState.SLEEPING?needs.sleepDrainMultiplier():1) * (thirst>=needs.severe()?needs.severeDrainMultiplier():1) * growthScale() * weatherEffects().animalDrain()
                * (diet()==DietType.PLANTS ? droughtDrainMultiplier() : 1) * dt);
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
    protected final void onEnergyDepleted() { die(thirst>=needs.severe()?DeathCause.DEHYDRATION:DeathCause.STARVATION); }
    public final double energyDrain() { return energyDrain; }
    public abstract DietType diet();
    public final double visionRadius() { return config().vision() * (state==AnimalState.SLEEPING?needs.sleepVisionMultiplier():1) * growthScale() * weatherEffects().vision(); }
    /** Overrides this tick's steering for a hazard; the configured behavior remains swappable and intact. */
    @Override public final void fleeFrom(double x,double y) {
        if(!isAlive())return;
        double dx=x()-x,dy=y()-y,distance=Math.hypot(dx,dy);
        if(distance==0){dx=(id()%2==0 ? 1 : -1);dy=0;distance=1;}
        steering=new Steering(dx/distance,dy/distance,com.ecosphere.sim.WeatherEffects.fireFleeFactor());
        state=AnimalState.FLEEING;foodTarget=null;actionRemaining=0;
    }
    @Override public final Set<SpeciesType> preyTypes() { return config().preyTypes(); }
    public final boolean isHungry() { return energy() < maxEnergy() * Math.min(1,config().hungerThreshold()*seasonEffects().appetite()); }
    public final AnimalState getState() { return isAlive() ? state : AnimalState.DEAD; }
    public final void transitionTo(AnimalState next) {
        java.util.Objects.requireNonNull(next);
        if (next==AnimalState.DEAD && isAlive()) { throw new IllegalArgumentException("Use die with a cause"); }
        if(next==AnimalState.DRINKING && !atWaterDestination())throw new IllegalStateException("Drinking requires an adjacent shoreline destination");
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
    @Override protected final void onDeath() { if(deathHandler!=null)deathBody=deathHandler.apply(this); state=AnimalState.DEAD; actionRemaining=0; foodTarget=null; }
    @Override public final void resolveActions(SpatialGrid grid,com.ecosphere.event.EventBus events,double time) {
        if(isAlive()&&actionRemaining==0&&state!=AnimalState.FLEEING&&scavengeTarget!=null&&isHungry()&&Math.hypot(x()-scavengeTarget.x(),y()-scavengeTarget.y())<=(size()+scavengeTarget.size())/2+config().interactionPadding()) {
            double energy=scavengeTarget.energyValue();scavengeTarget.beEaten();if(herd==null)gainEnergy(energy);else herd.shareMeal(this,energy);if(energy>0){state=AnimalState.EATING;actionRemaining=config().eatingDuration();events.publish(new com.ecosphere.event.SimEvent(com.ecosphere.event.SimEvent.Type.ATE,time,id(),species(),null,scavengeTarget.id()));}scavengeTarget=null;
        }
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
        edible.beEaten();
        if(foodTarget.animal().isPresent()&&foodTarget.animal().get().deathBody!=null){var body=foodTarget.animal().get().deathBody;gain=body.energyValue();body.beEaten();}
        if(herd==null)gainEnergy(gain);else herd.shareMeal(this,gain);
        events.publish(new com.ecosphere.event.SimEvent(com.ecosphere.event.SimEvent.Type.ATE,time,id(),species(),null,foodTarget.id()));
        foodTarget=null; state=AnimalState.EATING; actionRemaining=config().eatingDuration();
    }
    @Override protected final com.ecosphere.sim.SaveData.AnimalData presentationAnimalSnapshot() {
        return new com.ecosphere.sim.SaveData.AnimalData(getState(),actionRemaining,0,steering,com.ecosphere.sim.RandomState.initial(),com.ecosphere.sim.SaveData.BehaviorData.simple("HUNT"),avoidance.snapshot(),needSnapshot());
    }
    @Override protected final com.ecosphere.sim.SaveData.AnimalData animalSnapshot() {
        return new com.ecosphere.sim.SaveData.AnimalData(getState(),actionRemaining,
                foodTarget!=null && foodTarget.isAlive() ? foodTarget.id() : 0,steering,
                com.ecosphere.sim.RandomState.capture(actionRandom),behavior.snapshot(),avoidance.snapshot(),needSnapshot());
    }
    @Override protected final void restoreAnimal(com.ecosphere.sim.SaveData.AnimalData data,java.util.Map<Long,LivingThing> entities,java.util.Set<Long> allocatedIds) {
        if(data==null){configureBehavior(new Random(0));return;}
        nonnegative(data.actionRemaining());
        AnimalState restoredState=data.state()==null?(isAlive()?AnimalState.WANDERING:AnimalState.DEAD):data.state();
        if((restoredState==AnimalState.DEAD)==isAlive() || data.actionRemaining()>Math.max(config().eatingDuration(),config().restDuration()))throw new IllegalArgumentException("Invalid animal action");
        var n=data.needs()==null?new com.ecosphere.sim.SaveData.NeedData(0,0,false,0,0,0):data.needs();
        for(double v:new double[]{n.thirst(),n.dehydrationSeconds(),n.waterX(),n.waterY(),n.waterRetry()})nonnegative(v);
        if(n.thirst()>1||n.dehydrationSeconds()>needs.dehydrationGrace()||n.waterX()>=4096||n.waterY()>=4096||n.waterRetry()>needs.waterRetrySeconds())throw new IllegalArgumentException("Invalid animal needs");
        thirst=n.thirst();dehydrationSeconds=n.dehydrationSeconds();hasWaterTarget=n.hasWaterTarget();waterX=n.waterX();waterY=n.waterY();waterRetry=n.waterRetry();
        // Finishing a drink clears the target before the next decision changes DRINKING.
        // Preserve that valid zero-thirst tick exactly, including its saved strategy/RNG.
        if(restoredState==AnimalState.DRINKING&&!atWaterDestination()&&thirst>0){restoredState=AnimalState.WANDERING;hasWaterTarget=false;}
        var nav=data.avoidance();
        if(nav==null)nav=new com.ecosphere.sim.SaveData.AvoidanceData(false,0,0,0,0,Double.MAX_VALUE,0,0,0,0,0,0);
        // Navigation may remember a deceased target until the next decision; allocated IDs remain valid memory.
        long goal=allocatedIds.contains(nav.goalId())?nav.goalId():0,ignored=allocatedIds.contains(nav.ignoredId())?nav.ignoredId():0;
        if(goal!=nav.goalId()||ignored!=nav.ignoredId())nav=new com.ecosphere.sim.SaveData.AvoidanceData(nav.initialized(),nav.anchorX(),nav.anchorY(),nav.window(),goal,goal==0?Double.MAX_VALUE:nav.goalBest(),goal==0?0:nav.goalWait(),nav.escapeX(),nav.escapeY(),nav.escapeTime(),ignored,ignored==0?0:nav.ignoreTime());
        avoidance.restore(nav);
        if(data.behavior()==null)setBehavior(defaultBehavior(new Random(0)));else setBehavior(BehaviorStrategy.restore(data.behavior()));
        steering=data.steering()==null?new Steering(0,0,0):data.steering();
        actionRandom=com.ecosphere.sim.RandomState.restore(data.randomState()==null?com.ecosphere.sim.RandomState.initial():data.randomState());state=restoredState;actionRemaining=data.actionRemaining();
        foodTarget=entities.get(data.foodTargetId());
        if(foodTarget!=null&&(!foodTarget.isAlive()||foodTarget==this||!preyTypes().contains(foodTarget.species())))foodTarget=null;
    }
    protected final BehaviorStrategy defaultBehavior(Random random) { return BehaviorProfiles.create(this,random,config().behaviorOrder()); }
    public abstract BehaviorStrategy foodBehavior();
    @Override
    public final void configureBehavior(Random random) { actionRandom=new Random(random.nextLong()); setBehavior(defaultBehavior(random)); }
    public final void setBehavior(BehaviorStrategy behavior) {
        this.behavior = java.util.Objects.requireNonNull(behavior);
        steering = new Steering(0, 0, 0);
    }
    @Override
    public final void prepareMovement(SpatialGrid grid, double dt) {
        if (!isAlive()) { steering = new Steering(0, 0, 0); return; }
        foodTarget=null;scavengeTarget=null;
        Perception perception=preparedPerception==null?new Perception(this,grid):preparedPerception;preparedPerception=null;
        boolean danger=!perception.predators().isEmpty() || (herd!=null&&herd.threat()!=null);
        if(actionRemaining>0 && !danger && thirst<needs.urgent()){steering=new Steering(0,0,0);return;}
        actionRemaining=0;decisionState=state;state=AnimalState.WANDERING;
        behavior.observe(this,perception,dt);
        Steering result = behavior.decide(this, perception, dt);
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
            if (canTraverse(terrain, x, y)) { moveTo(x, y); }
            else {
                if (canTraverse(terrain, x, y())) { moveTo(x, y()); }
                if (canTraverse(terrain, x(), y)) { moveTo(x(), y); }
            }
        }
    }
    protected boolean traverses(com.ecosphere.world.TerrainSurface surface){return surface!=com.ecosphere.world.TerrainSurface.WATER&&(surface!=com.ecosphere.world.TerrainSurface.MOUNTAIN||config().habitat().contains(Biome.MOUNTAIN));}
    public final boolean canTraverse(TerrainGenerator terrain, double x, double y) {
        if(x<0||y<0||x>=4096||y>=4096)return false;
        return traverses(terrain.surfaceAt((int)Math.floor(x),(int)Math.floor(y)));
    }
}
