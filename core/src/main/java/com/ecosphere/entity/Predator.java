package com.ecosphere.entity;
import com.ecosphere.species.SpeciesType;
/** Demonstrates inheritance with a configured diet and ordered feeding strategies. */
public abstract class Predator extends Animal {
    protected Predator(long id,double x,double y,SpeciesType type) { super(id,x,y,type); }
    @Override public final DietType diet() { return DietType.ANIMALS; }
    @Override public final com.ecosphere.behavior.BehaviorStrategy foodBehavior() { return new com.ecosphere.behavior.HuntBehavior(); }
}
