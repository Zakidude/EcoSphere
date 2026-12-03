package com.ecosphere.species;
import com.ecosphere.entity.Herbivore;
import static com.ecosphere.world.Biome.*;
import java.util.Set;
/** Demonstrates inheritance with species-specific constructor configuration. */
public final class Deer extends Herbivore {
    public Deer(long id, double x, double y) {
        super(id, x, y, 8, 1800, 120, 0.04, 1.8, 0xE8B780, SpeciesType.DEER, Set.of(GRASSLAND, FOREST));
    }
    @Override public double visionRadius() { return 36; }
}
