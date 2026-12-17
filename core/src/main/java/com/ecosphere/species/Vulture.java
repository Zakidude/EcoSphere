package com.ecosphere.species;
import com.ecosphere.entity.Predator;
import com.ecosphere.world.TerrainSurface;
/** Demonstrates inheritance with polymorphic flight traversal and a carrion-only diet. */
public final class Vulture extends Predator {
    public Vulture(long id,double x,double y){super(id,x,y,SpeciesType.VULTURE);}
    @Override protected boolean traverses(TerrainSurface surface){return true;}
}
