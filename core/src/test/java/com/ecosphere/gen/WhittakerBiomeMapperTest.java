package com.ecosphere.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.ecosphere.world.Biome;
import org.junit.jupiter.api.Test;

/** Demonstrates Strategy polymorphism through the BiomeMapper interface. */
class WhittakerBiomeMapperTest {
    private final BiomeMapper mapper = new WhittakerBiomeMapper();

    @Test
    void elevationBoundariesAndPrecedence() {
        assertEquals(Biome.OCEAN, mapper.map(Math.nextDown(0.35), 0, 0));
        assertEquals(Biome.BEACH, mapper.map(0.35, 0, 0));
        assertEquals(Biome.BEACH, mapper.map(Math.nextDown(0.38), 1, 1));
        assertEquals(Biome.GRASSLAND, mapper.map(0.38, 0.5, 0.5));
        assertEquals(Biome.TUNDRA, mapper.map(0.67, 0.5, 0.2));
        assertEquals(Biome.SNOW, mapper.map(Math.nextUp(0.67), 0.5, 0.2));
        assertEquals(Biome.SNOW, mapper.map(0.84, 0.5, 0.2));
        assertEquals(Biome.MOUNTAIN, mapper.map(Math.nextUp(0.84), 0.5, 0.2));
        assertEquals(Biome.GRASSLAND, mapper.map(0.8, 0.5, 0.5));
    }

    @Test
    void climateBoundaries() {
        assertEquals(Biome.TUNDRA, mapper.map(0.5, 1, Math.nextDown(0.23)));
        assertEquals(Biome.GRASSLAND, mapper.map(0.5, 0.4, 0.23));
        assertEquals(Biome.FOREST, mapper.map(0.5, 0.45, 0.23));
        assertEquals(Biome.FOREST, mapper.map(0.8, 0.5, 0.23));
        assertEquals(Biome.DESERT, mapper.map(0.5, Math.nextDown(0.50), 0.46));
        assertEquals(Biome.GRASSLAND, mapper.map(0.5, 0.50, 0.46));
        assertEquals(Biome.GRASSLAND, mapper.map(0.5, 0.8, 0.46));
        assertEquals(Biome.FOREST, mapper.map(0.5, 0.45, Math.nextDown(0.46)));
        assertEquals(Biome.GRASSLAND, mapper.map(0.5, Math.nextDown(0.45), 0.35));
    }
}
