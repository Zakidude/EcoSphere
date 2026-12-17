package com.ecosphere.species;
import com.ecosphere.entity.Herbivore;
/** Demonstrates inheritance and constructor-configured specialization of Herbivore. */
public final class Goat extends Herbivore {
    public Goat(long id,double x,double y) { super(id,x,y,SpeciesType.GOAT); }
}
