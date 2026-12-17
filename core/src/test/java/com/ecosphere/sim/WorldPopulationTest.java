package com.ecosphere.sim;
import com.ecosphere.species.*;
import com.ecosphere.world.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
/** Tests regional density configuration, immutable biome reporting and camera-independent plant cadence. */
class WorldPopulationTest {
    @Test void densitiesRespectHabitatsAndTundraGrassIsSparse() {
        for(var biome:Biome.values())for(var species:SpeciesType.values()) {
            double value=PopulationConfig.density(biome,species);assertTrue(value>=0);
            if(value>0)assertTrue(SpeciesConfig.forType(species).habitat().contains(biome));
        }
        assertTrue(PopulationConfig.density(Biome.TUNDRA,SpeciesType.GRASS)<PopulationConfig.density(Biome.GRASSLAND,SpeciesType.GRASS));
        assertTrue(PopulationConfig.initialAnimalBudget()>=1500);assertTrue(PopulationConfig.initialPlantBudget()<=PopulationConfig.plantBudget());
    }
    @Test void foundersHaveDistributedAgesEnergyAndCooldownsWithoutConsumingDifferentReplayState() {
        var first=new Simulation(42);first.populate();var second=new Simulation(42);second.populate();
        assertEquals(first.snapshot("2026-12-04T00:00:00Z"),second.snapshot("2026-12-04T00:00:00Z"));assertEquals(0,WorldClock.getInstance().time());
        var rabbits=first.entities().stream().filter(e->e.species()==SpeciesType.RABBIT).toList();
        assertTrue(rabbits.stream().map(e->e.age()).distinct().count()>100);
        assertTrue(rabbits.stream().allMatch(e->e.age()>0&&e.age()<e.maxAge()&&!e.isBaby()));
        var founder=new com.ecosphere.species.Rabbit(1,0,0);assertThrows(IllegalArgumentException.class,()->founder.initializePopulation(1,.5,.5));
        founder.initializePopulation(.2,.8,.4);assertThrows(IllegalStateException.class,()->founder.initializePopulation(.2,.8,.4));
    }
    @Test void shorelineWarmupChangesOnlyCacheWarmth() {
        var terrain=new com.ecosphere.gen.TerrainGenerator((x,y)->x<100?-1:0,(x,y)->0,(x,y)->0,(e,m,t)->e<.35?Biome.OCEAN:Biome.GRASSLAND);
        var cold=new WaterLookup(terrain);var warm=new WaterLookup(terrain);warm.prepareNear(120,100,32);warm.warmNext(8);
        assertTrue(warm.cachedChunkCount()>0);assertEquals(cold.nearest(120,100,32),warm.nearest(120,100,32));
        warm.warmNext(64);int before=warm.cachedChunkCount();warm.prepareRemainder();warm.warmNext(2);assertEquals(before+2,warm.cachedChunkCount());
        assertEquals(cold.nearest(120,100,32),warm.nearest(120,100,32));
        assertThrows(IllegalArgumentException.class,()->warm.warmNext(-1));
    }
    @Test void reportsAreImmutableAndPlantsHaveIdenticalSchedulesRegardlessOfCameraFocus() {
        var a=new Simulation(42);var b=new Simulation(42);
        var first=a.spawn(SpeciesType.GRASS,2048,2048).orElseThrow();var second=b.spawn(SpeciesType.GRASS,2048,2048).orElseThrow();
        a.configureLod(true,0,0,1);b.configureLod(true,2048,2048,1);
        for(int tick=0;tick<43;tick++) {a.advance(.05);b.advance(.05);assertEquals(first.snapshot(),second.snapshot());}
        var report=BiomePopulationReport.sample(a);long total=report.counts().values().stream().flatMap(row->row.values().stream()).mapToLong(Long::longValue).sum();
        assertEquals(a.entities().size(),total);assertEquals(a.time(),report.time());
        assertThrows(UnsupportedOperationException.class,()->report.counts().clear());
        assertThrows(UnsupportedOperationException.class,()->report.counts().get(Biome.GRASSLAND).clear());
    }
}
