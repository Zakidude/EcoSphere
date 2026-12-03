package com.ecosphere.species;
import com.ecosphere.entity.Herbivore;
/** Demonstrates inheritance with centralized species configuration. */
public final class Deer extends Herbivore {
    public Deer(long id,double x,double y) { super(id,x,y,SpeciesType.DEER); }
}
