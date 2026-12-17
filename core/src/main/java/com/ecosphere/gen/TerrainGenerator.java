package com.ecosphere.gen;

import com.ecosphere.world.Tile;
import java.util.Objects;

/** Demonstrates composition and Strategy injection to generate terrain with deterministic sampling and thread-confined, noncausal memoization. */
public final class TerrainGenerator {
    private static final long MOISTURE_SEED_OFFSET = 0x632BE59BD9B4E019L;
    private static final long TEMPERATURE_SEED_OFFSET = 0x9E3779B97F4A7C15L;
    private static final double ELEVATION_CONTRAST = 1.35;
    private static final double TEMPERATURE_BIAS = 0.10;
    private static final double ELEVATION_COOLING = 0.35;
    private static final int CACHE_SIZE=1<<18;
    private static final byte ELEVATION_READY=1,TILE_READY=2;
    /** Fixed-size direct map; immutable tiles and thread confinement avoid cross-thread cache races. */
    private static final class TileCache {
        private final long[] keys=new long[CACHE_SIZE];
        private final Tile[] tiles=new Tile[CACHE_SIZE];
        private final byte[] state=new byte[CACHE_SIZE];
        private double[] elevations;
    }
    private final ThreadLocal<TileCache> cache=ThreadLocal.withInitial(TileCache::new);
    private Long seed;
    private final NoiseGenerator elevation;
    private final NoiseGenerator moisture;
    private final NoiseGenerator temperature;
    private final BiomeMapper mapper;

    public TerrainGenerator(long seed) {
        this(seed, new WhittakerBiomeMapper());
        this.seed=seed;
    }

    public TerrainGenerator(long seed, BiomeMapper mapper) {
        this(new FractalNoise(new SimplexNoise(seed), 3, 0.5, 2.0, 0.003),
                new FractalNoise(new SimplexNoise(seed + MOISTURE_SEED_OFFSET), 3, 0.5, 2.0, 0.004),
                new FractalNoise(new SimplexNoise(seed + TEMPERATURE_SEED_OFFSET), 2, 0.5, 2.0, 0.0015),
                mapper);
    }

    /** Allows independent noise strategies to be injected for controlled terrain generation. */
    public TerrainGenerator(NoiseGenerator elevation, NoiseGenerator moisture,
                            NoiseGenerator temperature, BiomeMapper mapper) {
        this.elevation = Objects.requireNonNull(elevation, "elevation");
        this.moisture = Objects.requireNonNull(moisture, "moisture");
        this.temperature = Objects.requireNonNull(temperature, "temperature");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    /** Pure for deterministic injected strategies; coordinates are world tile coordinates. */
    public Tile tileAt(int x,int y) {
        // Arbitrary injected strategies can be stateful; only standard seeded terrain is memoized.
        if(seed==null)return sampleTile(x,y,sampleElevation(x,y));
        long key=coordinateKey(x,y);int slot=slot(key);var local=cache.get();boolean hit=local.state[slot]!=0&&local.keys[slot]==key;
        if(hit&&local.state[slot]==TILE_READY)return local.tiles[slot];
        double elevation=hit?local.elevations[slot]:sampleElevation(x,y);
        Tile result=sampleTile(x,y,elevation);local.keys[slot]=key;local.tiles[slot]=result;local.state[slot]=TILE_READY;return result;
    }
    /** Exact traversal projection; custom mappers retain their full sampling contract. */
    public com.ecosphere.world.TerrainSurface surfaceAt(int x,int y) {
        if(seed==null)return com.ecosphere.world.TerrainSurface.fromBiome(tileAt(x,y).biome());
        long key=coordinateKey(x,y);int slot=slot(key);var local=cache.get();double elevation;
        if(local.state[slot]!=0&&local.keys[slot]==key)elevation=local.state[slot]==TILE_READY?local.tiles[slot].elevation():local.elevations[slot];
        else {
            elevation=sampleElevation(x,y);if(local.elevations==null)local.elevations=new double[CACHE_SIZE];
            local.keys[slot]=key;local.tiles[slot]=null;local.elevations[slot]=elevation;local.state[slot]=ELEVATION_READY;
        }
        return WhittakerBiomeMapper.surface(elevation);
    }
    /** Exact biome-only query avoids climate layers when elevation already determines the result. */
    public com.ecosphere.world.Biome biomeAt(int x,int y) {
        if(seed==null)return tileAt(x,y).biome();
        return switch(surfaceAt(x,y)) {
            case WATER -> com.ecosphere.world.Biome.OCEAN;
            case MOUNTAIN -> com.ecosphere.world.Biome.MOUNTAIN;
            case LAND -> tileAt(x,y).biome();
        };
    }
    private static long coordinateKey(int x,int y){return ((long)x<<32)|(y&0xffffffffL);}
    private static int slot(long hash){hash=(hash^(hash>>>30))*0xbf58476d1ce4e5b9L;hash=(hash^(hash>>>27))*0x94d049bb133111ebL;return (int)(hash^(hash>>>31))&(CACHE_SIZE-1);}
    private double sampleElevation(int x,int y){return unit(0.5+elevation.sample(x,y)*0.5*ELEVATION_CONTRAST);}
    private Tile sampleTile(int x,int y,double height) {
        double wetness=unit(0.5+moisture.sample(x,y)*0.5);
        double heat=unit(0.5+temperature.sample(x,y)*0.5+TEMPERATURE_BIAS-ELEVATION_COOLING*height);
        return new Tile(height,wetness,heat,mapper.map(height,wetness,heat));
    }

    /** Only the standard seed-based generator can be reconstructed without saving terrain strategies. */
    public java.util.OptionalLong seed() { return seed==null ? java.util.OptionalLong.empty() : java.util.OptionalLong.of(seed); }
    private static double unit(double value) {
        return Math.clamp(value, 0.0, 1.0);
    }
}
