package com.ecosphere.entity;
import com.ecosphere.species.*;
/** Demonstrates inheritance and Edible polymorphism with stationary energy growth and seed reproduction. */
public abstract class Plant extends LivingThing implements Edible {
    protected Plant(long id,double x,double y,SpeciesType type) { this(id,x,y,type,SpeciesConfig.forType(type)); }
    private Plant(long id,double x,double y,SpeciesType type,SpeciesConfig c) {
        super(id,x,y,c.maxAge(),c.maxEnergy(),c.maxEnergy()*c.plantInitialEnergyFraction(),c.size(),c.color(),type,c.habitat());
    }
    @Override protected final void onUpdate(double dt) {
        gainEnergy(growthRate()*(weatherSensitive() ? weatherEffects().grassGrowth() : 1)*dt);
        if(weatherSensitive() && weatherEffects().grassLoss()>0) {
            consumeEnergy(weatherEffects().grassLoss()*dt);
            if(energy()==0)die(DeathCause.DROUGHT);
        }
    }
    @Override public final int updatePeriodTicks() { return com.ecosphere.sim.PopulationConfig.plantPeriod(); }
    @Override public double nutrientGrowthRate(){return weatherSensitive()&&environmentAllowsReproduction()?config().growth():0;}
    @Override public double seedChanceMultiplier(){return providesFood()?1:seasonEffects().treeSeeds();}
    protected boolean weatherSensitive() { return false; }
    @Override public final boolean environmentAllowsReproduction() { return !weatherSensitive() || (weatherEffects().grassGrowth()>0&&seasonEffects().growth()>0); }
    @Override public final boolean canReproduce() { return environmentAllowsReproduction() && super.canReproduce(); }
    @Override public final void exposeToFire() { die(DeathCause.WILDFIRE); }
    @Override public final double energyValue() { return isAlive() && providesFood() ? energy() : 0; }
    @Override public final void beEaten() { if(providesFood()) { die(DeathCause.EATEN); } }
    @Override public final java.util.Optional<Edible> edible() {
        return !providesFood() ? java.util.Optional.empty() : java.util.Optional.of(this);
    }
    protected boolean providesFood() { return true; }
    public final double growthRate() { return config().growth()*seasonEffects().growth(); }
}
