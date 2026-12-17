package com.ecosphere.sim;
import com.ecosphere.species.SpeciesType;
import com.ecosphere.world.Biome;
import java.util.*;
/** Demonstrates encapsulation of regional densities, natural growth budgets and deterministic plant cadence. */
public final class PopulationConfig {
    private PopulationConfig() { }
    private static final Map<Biome,Map<SpeciesType,Double>> DENSITIES;
    static {
        var table=new EnumMap<Biome,Map<SpeciesType,Double>>(Biome.class);
        table.put(Biome.GRASSLAND,densities(1.0,1.3,.10,.10,2.5,.18,0,0,0,0));
        table.put(Biome.FOREST,densities(.8,1.4,.14,.10,2,.5,0,0,0,0));
        table.put(Biome.DESERT,densities(0,0,0,.03,0,0,.8,0,0,1.1));
        table.put(Biome.TUNDRA,densities(0,0,.07,0,.4,0,0,1.3,.2,0));
        table.put(Biome.SNOW,densities(0,0,0,0,0,0,0,0,.25,0));
        table.put(Biome.MOUNTAIN,densities(0,0,0,0,0,0,0,.8,0,0));
        DENSITIES=Map.copyOf(table);
    }
    private static Map<SpeciesType,Double> densities(double... values) {
        var map=new EnumMap<SpeciesType,Double>(SpeciesType.class);
        for(var type:SpeciesType.values())map.put(type,type.ordinal()<values.length?values[type.ordinal()]:.06);return Map.copyOf(map);
    }
    /** Expected count per 64x64 region made entirely of this biome, before global initial scaling. */
    public static double density(Biome biome,SpeciesType type) { return com.ecosphere.species.SpeciesConfig.forType(type).habitat().contains(biome)?DENSITIES.getOrDefault(biome,Map.of()).getOrDefault(type,0.0):0; }
    public static int worldSize() { return 4096; }
    public static int regionSize() { return 64; }
    public static int samplesPerRegion() { return 16; }
    public static int placementAttempts() { return 64; }
    public static int initialAnimalBudget() { return 1600; }
    public static int initialPlantBudget() { return 2600; }
    public static int animalBudget() { return 4000; }
    public static int plantBudget() { return 6000; }
    public static int warmupEntities() { return 792; }
    public static int warmupTicks() { return 128; }
    public static int seededWarmupTicks() { return 512; }
    public static int initialShorelineChunks() { return 128; }
    public static int shorelineChunksPerTick() { return 8; }
    public static int plantPeriod() { return 10; }
    public static double initialMinimumAgeFraction() { return .10; }
    public static double initialAgeRange() { return .65; }
    public static double initialMinimumEnergyFraction() { return .80; }
    public static double initialEnergyRange() { return .18; }
    public static int mountainEdgeDistance() { return 3; }
}
