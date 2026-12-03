package com.ecosphere.species;
import com.ecosphere.entity.Plant;
/** Demonstrates inheritance with centralized species configuration. */
public final class Grass extends Plant {
    @Override protected boolean weatherSensitive() { return true; }
    public Grass(long id,double x,double y) { super(id,x,y,SpeciesType.GRASS); }
}
