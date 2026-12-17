package com.ecosphere.species;
import com.ecosphere.entity.Plant;
/** Demonstrates inheritance and constructor-configured specialization of Plant. */
public final class Shrub extends Plant {
    public Shrub(long id,double x,double y) { super(id,x,y,SpeciesType.SHRUB); }
}
