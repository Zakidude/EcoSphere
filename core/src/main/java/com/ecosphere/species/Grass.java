package com.ecosphere.species;
import com.ecosphere.entity.Plant;
import static com.ecosphere.world.Biome.*;
import java.util.Set;
/** Demonstrates inheritance with species-specific growth and appearance configuration. */
public final class Grass extends Plant {
    public Grass(long id, double x, double y) {
        super(id, x, y, 1200, 30, 0.12, 0.65, 0xBDFF66, SpeciesType.GRASS, Set.of(GRASSLAND, FOREST));
    }
}
