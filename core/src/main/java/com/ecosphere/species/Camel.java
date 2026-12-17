package com.ecosphere.species;
import com.ecosphere.entity.Herbivore;
/** Demonstrates inheritance and constructor-configured specialization of Herbivore. */
public final class Camel extends Herbivore {
    public Camel(long id,double x,double y) { super(id,x,y,SpeciesType.CAMEL); }
    @Override protected double droughtDrainMultiplier() { return weatherEffects().herbivoreDrain()>1 ? config().droughtTolerance() : weatherEffects().herbivoreDrain(); }
}
