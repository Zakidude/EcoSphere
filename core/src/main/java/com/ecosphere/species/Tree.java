package com.ecosphere.species;
import com.ecosphere.entity.Plant;
/** Demonstrates inheritance with centralized species configuration. */
public final class Tree extends Plant {
    public Tree(long id,double x,double y) { super(id,x,y,SpeciesType.TREE); }
    @Override protected boolean providesFood() { return false; }
}
