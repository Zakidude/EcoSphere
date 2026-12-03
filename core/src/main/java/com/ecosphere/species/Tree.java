package com.ecosphere.species;
import com.ecosphere.entity.Plant;
import static com.ecosphere.world.Biome.*;
import java.util.Set;
/** Demonstrates inheritance with species-specific growth and appearance configuration. */
public final class Tree extends Plant {
    public Tree(long id, double x, double y) {
        super(id, x, y, 7200, 250, 0.06, 3, 0x153D26, SpeciesType.TREE, Set.of(FOREST, GRASSLAND));
    }
}
