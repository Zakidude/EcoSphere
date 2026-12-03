package com.ecosphere.species;
import com.ecosphere.entity.Predator;
import static com.ecosphere.world.Biome.*;
import java.util.Set;
/** Demonstrates inheritance with species-specific constructor configuration. */
public final class Wolf extends Predator {
    public Wolf(long id, double x, double y) {
        super(id, x, y, 9, 2200, 150, 0.05, 1.7, 0xB7C7DC, SpeciesType.WOLF, Set.of(GRASSLAND, FOREST, TUNDRA));
    }
    @Override public double visionRadius() { return 48; }
    @Override public Set<SpeciesType> preyTypes() { return Set.of(SpeciesType.DEER, SpeciesType.RABBIT); }
}
