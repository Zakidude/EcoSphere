package com.ecosphere.gen;

import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.world.Biome;
import com.ecosphere.world.Tile;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Demonstrates composition by testing terrain determinism and independent injected layers. */
class TerrainGeneratorTest {
    @Test
    void sameSeedIsIdenticalInAnySamplingOrderAndDifferentSeedsDiffer() {
        TerrainGenerator first = new TerrainGenerator(42);
        TerrainGenerator same = new TerrainGenerator(42);
        TerrainGenerator different = new TerrainGenerator(43);
        int differences = 0;
        for (int i = -200; i <= 200; i++) {
            Tile expected = first.tileAt(i * 17, i * -31);
            same.tileAt(2000 - i, i * 19); // Interleaving must not change any later result.
            assertEquals(expected, same.tileAt(i * 17, i * -31));
            if (!expected.equals(different.tileAt(i * 17, i * -31))) { differences++; }
            assertUnit(expected.elevation());
            assertUnit(expected.moisture());
            assertUnit(expected.temperature());
        }
        assertTrue(differences > 390);
        assertEquals(first.tileAt(Integer.MIN_VALUE, Integer.MAX_VALUE),
                same.tileAt(Integer.MIN_VALUE, Integer.MAX_VALUE));
    }

    @Test
    void temperatureDecreasesWithElevationAndMapperIsReplaceable() {
        NoiseGenerator low = (x, y) -> -0.5;
        NoiseGenerator high = (x, y) -> 0.5;
        NoiseGenerator middle = (x, y) -> 0;
        BiomeMapper custom = (height, moisture, temperature) -> Biome.BEACH;
        Tile lowTile = new TerrainGenerator(low, middle, middle, custom).tileAt(9, -4);
        Tile highTile = new TerrainGenerator(high, middle, middle, custom).tileAt(9, -4);
        assertTrue(highTile.temperature() < lowTile.temperature());
        assertEquals(lowTile.moisture(), highTile.moisture());
        assertEquals(Biome.BEACH, highTile.biome());
        assertEquals(Biome.BEACH, new TerrainGenerator(42, custom).tileAt(12, 34).biome());
        assertThrows(NullPointerException.class, () -> new TerrainGenerator(42, null));
    }

    @Test void memoizationEvictionAndConcurrentReadersDoNotChangeTiles() throws Exception {
        var generator=new TerrainGenerator(42);var expected=generator.tileAt(12,-9);assertSame(expected,generator.tileAt(12,-9));
        for(int i=0;i<100000;i++)generator.tileAt(i,i*-3);
        assertEquals(expected,generator.tileAt(12,-9));
        try(var executor=java.util.concurrent.Executors.newFixedThreadPool(3)) {
            var jobs=new java.util.ArrayList<java.util.concurrent.Future<Tile>>();
            for(int i=0;i<12;i++)jobs.add(executor.submit(()->{for(int j=0;j<100;j++)generator.tileAt(j,-j);return generator.tileAt(12,-9);}));
            for(var job:jobs)assertEquals(expected,job.get());
        }
    }
    @Test void arbitraryInjectedStrategiesRetainTheirSamplingContract() {
        var calls=new java.util.concurrent.atomic.AtomicInteger();
        var generator=new TerrainGenerator((x,y)->calls.getAndIncrement()%2==0?-.2:.2,(x,y)->0,(x,y)->0,(e,m,t)->Biome.GRASSLAND);
        assertNotEquals(generator.tileAt(1,1).elevation(),generator.tileAt(1,1).elevation());
    }
    @ParameterizedTest(name = "seed {0}: target bands expanded by {1} percentage points")
    @CsvSource({"42, 0", "7, 4", "1234, 4"})
    void biomeSharesStayWithinBandsInTwoThousandSquareArea(long seed, double tolerance) {
        TerrainGenerator generator = new TerrainGenerator(seed);
        // Biome enum order: ocean, beach, grassland, forest, desert, tundra, snow, mountain.
        double[] minimumShares = {18, 3, 20, 14, 8, 6, 3, 3};
        double[] maximumShares = {28, 6, 28, 22, 14, 12, 6, 6};
        long[] counts = new long[Biome.values().length];
        for (int y = 0; y < 2000; y++) {
            for (int x = 0; x < 2000; x++) {
                counts[generator.tileAt(x, y).biome().ordinal()]++;
            }
        }
        System.out.println("Biome coverage: seed=" + seed + ", x=[0,1999], y=[0,1999], tiles=4000000");
        for (Biome biome : Biome.values()) {
            long count = counts[biome.ordinal()];
            System.out.printf(Locale.ROOT, "%s: %d (%.4f%%)%n", biome, count, count * 100.0 / 4_000_000);
        }
        for (Biome biome : Biome.values()) {
            int index = biome.ordinal();
            double share = counts[index] * 100.0 / 4_000_000;
            double minimum = Math.max(0, minimumShares[index] - tolerance);
            double maximum = Math.min(100, maximumShares[index] + tolerance);
            assertTrue(counts[index] > 0, () -> "Missing biome: " + biome + " for seed " + seed);
            assertTrue(share >= minimum && share <= maximum,
                    () -> "Seed " + seed + " " + biome + ": " + share
                            + "% outside [" + minimum + ", " + maximum + "]%");
        }
    }

    private static void assertUnit(double value) {
        assertTrue(Double.isFinite(value) && value >= 0 && value <= 1);
    }
}
