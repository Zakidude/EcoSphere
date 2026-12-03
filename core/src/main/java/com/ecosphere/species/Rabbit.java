package com.ecosphere.species;
import com.ecosphere.entity.Herbivore;
import static com.ecosphere.world.Biome.*;
import java.util.Set;
/** Demonstrates inheritance with species-specific constructor configuration. */
public final class Rabbit extends Herbivore {
    public Rabbit(long id, double x, double y) {
        super(id, x, y, 11, 900, 60, 0.025, 0.9, 0xF4ECE1, SpeciesType.RABBIT, Set.of(GRASSLAND, FOREST));
    }
    @Override public double visionRadius() { return 28; }
}
