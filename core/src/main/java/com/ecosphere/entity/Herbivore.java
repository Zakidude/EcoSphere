package com.ecosphere.entity;
import com.ecosphere.species.SpeciesType;
/** Demonstrates inheritance with a configured diet and ordered feeding strategies. */
public abstract class Herbivore extends Animal {
    protected Herbivore(long id,double x,double y,SpeciesType type) { super(id,x,y,type); }
    @Override public final DietType diet() { return DietType.PLANTS; }
    @Override public final com.ecosphere.behavior.BehaviorStrategy foodBehavior() { return new com.ecosphere.behavior.SeekFoodBehavior(); }
}
