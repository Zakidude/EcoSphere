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
            case DEER -> animal(8,1800,120,.15,1.8,0xE8B780,36,Set.of(GRASSLAND,FOREST),Set.of(SpeciesType.GRASS),60,25,150,1000,25,.55,.25,.80);
            case RABBIT -> animal(11,1200,60,.12,.9,0xF4ECE1,28,Set.of(GRASSLAND,FOREST),Set.of(SpeciesType.GRASS),30,12,100,1200,40,.55,.20,.80);
            case WOLF -> animal(11,2200,150,.10,1.7,0xB7C7DC,48,Set.of(GRASSLAND,FOREST,TUNDRA),Set.of(SpeciesType.DEER,SpeciesType.RABBIT),90,35,240,220,6,.55,.25,.90);
            case FOX -> animal(13,1500,90,.10,1.2,0xF77838,40,Set.of(GRASSLAND,FOREST,DESERT),Set.of(SpeciesType.RABBIT),60,18,200,220,8,.60,.35,.90);
            case GRASS -> new SpeciesConfig(0,1200,30,0,.25,.65,0xBDFF66,Set.of(GRASSLAND,FOREST,TUNDRA),0,Set.of(),20,.55,4,25,.35,40,64,5,4500,0,0,0,400);
            case VULTURE -> animal(13,3200,240,.08,1.2,0x6C536F,160,Set.of(GRASSLAND,FOREST,DESERT,TUNDRA),Set.of(),120,20,300,130,0,.6,.20,.90);
            case CAMEL -> animal(6,2600,180,.10,2.1,0xD8A85D,60,Set.of(DESERT),Set.of(SpeciesType.SHRUB),100,25,240,260,0,.55,.35,.80);
            case GOAT -> animal(8.5,1700,110,.10,1.3,0xC5B6A7,48,Set.of(MOUNTAIN,TUNDRA),Set.of(SpeciesType.GRASS),60,18,180,320,0,.55,.35,.80);
            case POLAR_BEAR -> animal(9.5,3000,220,.16,2.2,0xE7F6FF,75,Set.of(TUNDRA,SNOW),Set.of(SpeciesType.GOAT,SpeciesType.RABBIT),120,35,300,140,0,.6,.20,.90);
            case SHRUB -> new SpeciesConfig(0,2400,45,0,.22,.85,0x88A84A,Set.of(DESERT),0,Set.of(),30,.55,7,60,.25,20,45,3,900,0,0,0,0);
            case TREE -> new SpeciesConfig(0,7200,250,0,.1,3,0x153D26,Set.of(GRASSLAND,FOREST),0,Set.of(),120,.5,20,300,.08,25,60,3,500,0,0,0,60);
        };
    }
    private static SpeciesConfig animal(double speed,double age,double energy,double drain,double size,int color,
            double vision,Set<Biome> habitat,Set<SpeciesType> prey,double maturity,double cost,double cooldown,
            int cap,int count,double chance,double births,double hunger) {
        return new SpeciesConfig(speed,age,energy,drain,0,size,color,habitat,vision,prey,maturity,.85,cost,cooldown,
                births,12,32,6,cap,hunger,chance,2,count);
    }
    /** Previous valid saves can temporarily exceed new safety limits; new births remain blocked there. */
    public static int legacyRestoreCap(SpeciesType type) {
        return switch(type){case DEER,RABBIT->2000;case WOLF,FOX,SHRUB->1500;case GRASS->6000;case TREE->700;case CAMEL->600;case GOAT->650;case POLAR_BEAR->350;case VULTURE->180;};
    }
    /** Species-specific environmental adaptations are configuration, never type tests in movement logic. */
    public double droughtTolerance() { return .75; }
    public boolean acceptsHabitat(com.ecosphere.gen.TerrainGenerator terrain,double x,double y) {
        if(x<0||y<0||x>=4096||y>=4096)return false;
        Biome biome=terrain.tileAt((int)x,(int)y).biome();
        if(!habitat.contains(biome))return false;
        // Only mountain-capable habitat configurations need an edge check.
        if(biome==MOUNTAIN) {
            int d=com.ecosphere.sim.PopulationConfig.mountainEdgeDistance();
            for(int[] offset:new int[][]{{d,0},{-d,0},{0,d},{0,-d}}) {
                int tx=(int)x+offset[0],ty=(int)y+offset[1];
                if(tx>=0&&ty>=0&&tx<4096&&ty<4096) {
                    Biome adjacent=terrain.tileAt(tx,ty).biome();
                    if(adjacent!=MOUNTAIN&&adjacent!=OCEAN)return true;
                }
            }
            return false;
        }
        return true;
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
    public double fleeFactor() { return 1.2; }
    public double huntFactor() { return 1.15; }
    public double wanderMinInterval() { return .5; }
    public double wanderIntervalRange() { return 2; }
    public double pauseChance() { return .12; }
    public double turnRate() { return .7; }
    /** Immutable per-species physiological and aggregate membership configuration. */
    public record Needs(double thirstRate,boolean nocturnal,SocialKind social) {
        public Needs { if(!Double.isFinite(thirstRate)||thirstRate<0||social==null)throw new IllegalArgumentException("Invalid need configuration"); }
        public double thirsty() { return .55; }
        public double urgent() { return .85; }
        public double severe() { return .95; }
        public double desertMultiplier() { return 1.8; }
        public double droughtMultiplier() { return 1.7; }
        public double drinkRate() { return .22; }
        public double drinkRange() { return .45; }
        public double dehydrationGrace() { return 45; }
        public double severeDrainMultiplier() { return 3; }
        public double sleepDrainMultiplier() { return .25; }
        public double sleepVisionMultiplier() { return .35; }
        public double restStart() { return .5; }
        public double waterSearchRadius() { return 128; }
        public double waterRetrySeconds() { return 8; }
        public double initialThirst(long id) { return Math.floorMod(id,97)/97.0*.15; }
        public int groupMaximum() { return social==SocialKind.PACK ? 6 : 12; }
        public int groupMinimum() { return social==SocialKind.PACK ? 3 : 2; }
        public double groupRadius() { return social==SocialKind.PACK ? 256 : 192; }
        public double healthyEnergyFraction() { return .35; }
        public double spacing() { return 3; }
        public double cohesionWeight() { return 1; }
        public double separationWeight() { return 2; }
        public double alignmentWeight() { return .5; }
        public double flankRadius() { return 6; }
        public double closeHuntRadius() { return 10; }
        public double mealShareRadius() { return 64; }
    }
    /** Closed aggregate configuration; no subclass tests are needed by social strategies. */
    public enum SocialKind { NONE, HERD, PACK }
    public static Needs needsFor(SpeciesType type) {
        return switch(type) {
            case CAMEL -> new Needs(.00025,false,SocialKind.HERD);
            case DEER -> new Needs(.002,false,SocialKind.HERD);
            case GOAT -> new Needs(.0018,false,SocialKind.HERD);
            case WOLF -> new Needs(.0018,true,SocialKind.PACK);
            case FOX -> new Needs(.0016,true,SocialKind.NONE);
            case POLAR_BEAR -> new Needs(.0014,false,SocialKind.NONE);
            case RABBIT -> new Needs(.0022,false,SocialKind.NONE);
            default -> new Needs(0,false,SocialKind.NONE);
        };
    }
    public java.util.List<com.ecosphere.behavior.BehaviorKind> behaviorOrder() {
        return java.util.List.of(com.ecosphere.behavior.BehaviorKind.values());
    }
}
