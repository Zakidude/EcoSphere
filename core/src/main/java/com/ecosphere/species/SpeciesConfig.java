package com.ecosphere.species;
import com.ecosphere.world.Biome;
import java.util.Set;
import static com.ecosphere.world.Biome.*;
/** Demonstrates immutable configuration: all species balance values are centralized rather than selected in logic. */
public record SpeciesConfig(double speed, double maxAge, double maxEnergy, double drain, double growth,
        double size, int color, Set<Biome> habitat, double vision, Set<SpeciesType> preyTypes,
        double maturityAge, double reproductionThreshold, double reproductionCost, double cooldown,
        double reproductionChance, double spawnRadius, double densityRadius, int densityCap, int hardCap,
        double hungerThreshold, double catchChance, double failedHuntCost, int initialCount) {
    public SpeciesConfig {
        habitat = Set.copyOf(habitat); preyTypes = Set.copyOf(preyTypes);
        for (double value : new double[] {speed,maxAge,maxEnergy,drain,growth,size,vision,maturityAge,
                reproductionThreshold,reproductionCost,cooldown,reproductionChance,spawnRadius,densityRadius,
                hungerThreshold,catchChance,failedHuntCost}) {
            if (!Double.isFinite(value) || value < 0) { throw new IllegalArgumentException("Invalid balance value"); }
        }
        if (maxAge<=0 || maxEnergy<=0 || size<=0 || cooldown<=0 || maturityAge<=0 || habitat.isEmpty()
                || densityCap<=0 || hardCap<=0 || initialCount<0 || initialCount>hardCap || color<0 || color>0xffffff
                || reproductionThreshold>1 || hungerThreshold>1 || catchChance>1 || reproductionChance>1
                || reproductionCost>=maxEnergy) { throw new IllegalArgumentException("Invalid species config"); }
    }
    public static SpeciesConfig forType(SpeciesType type) {
        return switch(type) {
            case DEER -> animal(8,1800,120,.15,1.8,0xE8B780,36,Set.of(GRASSLAND,FOREST),Set.of(SpeciesType.GRASS),60,25,150,2000,25,.55);
            case RABBIT -> animal(11,900,60,.12,.9,0xF4ECE1,28,Set.of(GRASSLAND,FOREST),Set.of(SpeciesType.GRASS),30,12,100,2000,40,.55);
            case WOLF -> animal(9,2200,150,.14,1.7,0xB7C7DC,48,Set.of(GRASSLAND,FOREST,TUNDRA),Set.of(SpeciesType.DEER,SpeciesType.RABBIT),90,35,240,1500,6,.55);
            case FOX -> animal(10,1500,90,.12,1.2,0xF77838,40,Set.of(GRASSLAND,FOREST,DESERT),Set.of(SpeciesType.RABBIT),60,18,200,1500,8,.45);
            case GRASS -> new SpeciesConfig(0,1200,30,0,.25,.65,0xBDFF66,Set.of(GRASSLAND,FOREST),0,Set.of(),20,.45,2,15,.45,12,20,20,1400,0,0,0,400);
            case TREE -> new SpeciesConfig(0,7200,250,0,.1,3,0x153D26,Set.of(GRASSLAND,FOREST),0,Set.of(),120,.4,10,240,.12,20,30,5,120,0,0,0,60);
        };
    }
    private static SpeciesConfig animal(double speed,double age,double energy,double drain,double size,int color,
            double vision,Set<Biome> habitat,Set<SpeciesType> prey,double maturity,double cost,double cooldown,
            int cap,int count,double chance) {
        return new SpeciesConfig(speed,age,energy,drain,0,size,color,habitat,vision,prey,maturity,.75,cost,cooldown,
                .2,4,16,12,cap,.8,chance,2,count);
    }
    public double babyScale() { return .5; }
    public double babyEnergyFraction() { return .55; }
    public double plantInitialEnergyFraction() { return .3; }
    public double eatingDuration() { return 1.5; }
    public double restDuration() { return 2; }
    public double foodYield() { return .6; }
    public double interactionPadding() { return .1; }
    public int spawnAttempts() { return 12; }
    public double wanderFactor() { return .65; }
    public double fleeFactor() { return 1.5; }
    public double huntFactor() { return 1.15; }
    public double wanderMinInterval() { return .5; }
    public double wanderIntervalRange() { return 2; }
    public double pauseChance() { return .12; }
    public double turnRate() { return .7; }
}
