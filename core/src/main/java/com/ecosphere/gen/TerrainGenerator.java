package com.ecosphere.gen;

import com.ecosphere.world.Tile;
import java.util.Objects;

/** Demonstrates composition and Strategy injection to generate terrain without mutable sampling state. */
public final class TerrainGenerator {
    private static final long MOISTURE_SEED_OFFSET = 0x632BE59BD9B4E019L;
    private static final long TEMPERATURE_SEED_OFFSET = 0x9E3779B97F4A7C15L;
    private static final double ELEVATION_CONTRAST = 1.35;
    private static final double TEMPERATURE_BIAS = 0.10;
    private static final double ELEVATION_COOLING = 0.35;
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
    public Tile tileAt(int x, int y) {
        double height = unit(0.5 + elevation.sample(x, y) * 0.5 * ELEVATION_CONTRAST);
        double wetness = unit(0.5 + moisture.sample(x, y) * 0.5);
        double heat = unit(0.5 + temperature.sample(x, y) * 0.5
                + TEMPERATURE_BIAS - ELEVATION_COOLING * height);
        return new Tile(height, wetness, heat, mapper.map(height, wetness, heat));
    }

    /** Only the standard seed-based generator can be reconstructed without saving terrain strategies. */
    public java.util.OptionalLong seed() { return seed==null ? java.util.OptionalLong.empty() : java.util.OptionalLong.of(seed); }
    private static double unit(double value) {
        return Math.clamp(value, 0.0, 1.0);
    }
}
