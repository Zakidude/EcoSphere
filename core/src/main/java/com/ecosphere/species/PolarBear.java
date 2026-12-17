package com.ecosphere.species;
import com.ecosphere.entity.Predator;
/** Demonstrates inheritance and constructor-configured specialization of Predator. */
public final class PolarBear extends Predator {
    public PolarBear(long id,double x,double y) { super(id,x,y,SpeciesType.POLAR_BEAR); }
}
