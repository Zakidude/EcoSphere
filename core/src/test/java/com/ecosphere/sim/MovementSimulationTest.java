package com.ecosphere.sim;
import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.entity.LivingThing;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.species.*;
import com.ecosphere.world.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Demonstrates deterministic strategy composition and spatial-index scaling under full simulation ticks. */
class MovementSimulationTest {
    private Simulation simulation(long seed) {
        TerrainGenerator terrain = new TerrainGenerator(seed);
        return new Simulation(terrain, new ChunkManager(terrain), new Random(seed));
    }
    @Test void sameSeedMatchesAfter1000TicksAndNoAnimalEntersForbiddenTerrain() {
        Simulation a = simulation(42), b = simulation(42); a.populate(); b.populate();
        var initialPlants = new HashMap<Long, double[]>();
        for (LivingThing entity : a.entities()) {
            if (entity.preyTypes().isEmpty() && (!entity.species().isAnimal())) {
                initialPlants.put(entity.id(), new double[] {entity.x(),entity.y()});
            }
        }
        boolean moved = false;
        for (int tick=0; tick<1000; tick++) {
            a.advance(.05); b.advance(.05);
            assertEquals(a.entities().size(), b.entities().size());
            for (int i=0;i<a.entities().size();i++) {
                LivingThing first=a.entities().get(i), second=b.entities().get(i);
                assertEquals(first.x(),second.x()); assertEquals(first.y(),second.y());
                assertTrue(first.x()>=0 && first.x()<4096 && first.y()>=0 && first.y()<4096);
                double[] plant=initialPlants.get(first.id());
                if (plant!=null) { assertEquals(plant[0],first.x()); assertEquals(plant[1],first.y()); }
                else {
                    Biome biome=a.terrain().tileAt((int) first.x(),(int) first.y()).biome();
                    assertTrue(first.animal().map(animal->animal.canTraverse(a.terrain(),first.x(),first.y())).orElse(biome!=Biome.OCEAN&&biome!=Biome.MOUNTAIN));
                    moved |= first.x()!=first.interpolatedX(0) || first.y()!=first.interpolatedY(0);
                }
            }
            assertEquals(a.entities().size(),a.spatialGrid().size());
        }
        assertTrue(moved);
        assertEquals(0,a.chunks().loadedChunkCount());
    }
    @Test void fiveThousandDenseEntitiesStayWithinLegacyStressBudget() {
        TerrainGenerator terrain=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->Biome.GRASSLAND);
        Simulation sim=new Simulation(terrain,new ChunkManager(terrain),new Random(42));
        Random placement=new Random(42);
        EntityFactory factory=new EntityFactory(new Random(42));
        SpeciesType[] species={SpeciesType.RABBIT,SpeciesType.RABBIT,SpeciesType.RABBIT,SpeciesType.RABBIT,SpeciesType.RABBIT,SpeciesType.RABBIT,SpeciesType.DEER,SpeciesType.DEER,SpeciesType.DEER,SpeciesType.DEER,SpeciesType.DEER,SpeciesType.WOLF,SpeciesType.FOX,SpeciesType.CAMEL,SpeciesType.CAMEL,SpeciesType.GOAT,SpeciesType.GOAT,SpeciesType.GOAT,SpeciesType.POLAR_BEAR,SpeciesType.VULTURE};
        for(int i=0;i<2000;i++) {
            var entity=(com.ecosphere.entity.Animal)factory.create(species[i%species.length],1536+placement.nextDouble()*1024,1536+placement.nextDouble()*1024);
            entity.setBehavior(com.ecosphere.behavior.BehaviorProfiles.create(entity,new Random(entity.id()),entity.config().behaviorOrder().stream().filter(kind->kind!=com.ecosphere.behavior.BehaviorKind.SLEEP).toList()));
            sim.addEntity(entity);
        }
        for(int i=0;i<3000;i++)sim.addEntity(factory.create(SpeciesType.GRASS,1536+placement.nextDouble()*1024,1536+placement.nextDouble()*1024));
        // This dense microbenchmark measures steady-state work; full-world tests include every real tick.
        int warmup=30;for(int i=0;i<warmup;i++) { sim.advance(.05); }
        long start=System.nanoTime();
        for(int i=0;i<100;i++) { sim.advance(.05); }
        double milliseconds=(System.nanoTime()-start)/1_000_000.0/100;
        System.out.printf(Locale.ROOT,"5000 entities (2000 animals, 3000 plants), 1024x1024 area, 30 warmup + 100 measured ticks: %.3f ms/tick; 50 ms stress budget%n",milliseconds);
        assertEquals(5000,sim.entities().size());
        assertEquals(warmup+100,sim.stepCount());
        assertTrue(milliseconds<50,"Average tick time: "+milliseconds+" ms");
        assertTrue(sim.averageTickMillis()>0);
    }
}
