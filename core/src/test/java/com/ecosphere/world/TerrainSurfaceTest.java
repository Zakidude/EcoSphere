package com.ecosphere.world;
import com.ecosphere.gen.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
/** Tests the climate-independent projection and equivalence of partially cached versus full tiles. */
class TerrainSurfaceTest {
    @Test void seededSurfaceEqualsFullBiomeWithEitherSamplingOrderAndCacheEviction() {
        var terrain=new TerrainGenerator(42);var cold=new TerrainGenerator(42);
        for(int i=0;i<12000;i++) {
            int x=(i*37)%4096,y=(i*71)%4096;
            var expected=cold.tileAt(x,y);var surface=terrain.surfaceAt(x,y);
            assertEquals(TerrainSurface.fromBiome(expected.biome()),surface);assertEquals(expected,terrain.tileAt(x,y));assertEquals(expected.biome(),terrain.biomeAt(x,y));
            assertEquals(surface,terrain.surfaceAt(x,y));
        }
        for(var biome:Biome.values())assertNotNull(TerrainSurface.fromBiome(biome));
        assertThrows(NullPointerException.class,()->TerrainSurface.fromBiome(null));
    }
    @Test void customMappingAndThresholdBoundariesRemainExact() {
        for(var biome:Biome.values()) {
            var custom=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->biome);
            assertEquals(TerrainSurface.fromBiome(biome),custom.surfaceAt(0,0));
        }
        var mapper=new WhittakerBiomeMapper();
        for(double elevation:new double[]{.34999,.35,.37999,.38,.83999,.84,.84001})
            assertEquals(TerrainSurface.fromBiome(mapper.map(elevation,.5,.5)),WhittakerBiomeMapper.surface(elevation));
    }
}
