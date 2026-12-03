package com.ecosphere.species;
import com.ecosphere.entity.Predator;
import static com.ecosphere.world.Biome.*;
import java.util.Set;
/** Demonstrates inheritance with species-specific constructor configuration. */
public final class Fox extends Predator {
    public Fox(long id, double x, double y) {
        super(id, x, y, 10, 1500, 90, 0.035, 1.2, 0xF77838, SpeciesType.FOX, Set.of(GRASSLAND, FOREST, DESERT));
    }
    @Override public double visionRadius() { return 40; }
    @Override public Set<SpeciesType> preyTypes() { return Set.of(SpeciesType.RABBIT); }
}
