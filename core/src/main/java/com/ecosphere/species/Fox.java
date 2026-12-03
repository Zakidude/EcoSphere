package com.ecosphere.species;
import com.ecosphere.entity.Predator;
/** Demonstrates inheritance with centralized species configuration. */
public final class Fox extends Predator {
    public Fox(long id,double x,double y) { super(id,x,y,SpeciesType.FOX); }
}
