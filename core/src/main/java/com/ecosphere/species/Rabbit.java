package com.ecosphere.species;
import com.ecosphere.entity.Herbivore;
/** Demonstrates inheritance with centralized species configuration. */
public final class Rabbit extends Herbivore {
    public Rabbit(long id,double x,double y) { super(id,x,y,SpeciesType.RABBIT); }
}
