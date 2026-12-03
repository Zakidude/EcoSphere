package com.ecosphere.species;
import com.ecosphere.entity.Predator;
/** Demonstrates inheritance with centralized species configuration. */
public final class Wolf extends Predator {
    public Wolf(long id,double x,double y) { super(id,x,y,SpeciesType.WOLF); }
}
