package com.ecosphere.behavior;
import com.ecosphere.entity.*;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.sim.*;
import com.ecosphere.species.*;
import com.ecosphere.world.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
/** Tests Strategy observation, persistent migration targets, prey rules and species adaptations. */
class MigrateBehaviorTest {
    @TempDir java.nio.file.Path folder;
    @Test void hungryAnimalsMigrateToFarFoodAndStopWhenFoodReturnsToVision() {
        var terrain=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->Biome.GRASSLAND);
        var grid=new SpatialGrid();var self=new Rabbit(1,100,100);self.configureTerrain(terrain);self.consumeEnergy(35);grid.insert(self);
        grid.insert(new Grass(2,250,100));var migration=new MigrateBehavior();
        for(int i=0;i<200;i++)migration.observe(self,new Perception(self,grid),.05);
        Steering steering=migration.decide(self,new Perception(self,grid),.05);
        assertNotNull(steering);assertTrue(steering.dx()>0);assertTrue(migration.migrating());
        assertEquals(migration.snapshot(),BehaviorStrategy.restore(migration.snapshot()).snapshot());
        grid.insert(new Grass(3,102,100));migration.observe(self,new Perception(self,grid),.05);
        assertNull(migration.decide(self,new Perception(self,grid),.05));assertFalse(migration.migrating());
        assertTrue(MigrationConfig.travelSeconds()>MigrationConfig.missingFoodSeconds());
        assertTrue(MigrationConfig.habitatProbes()>0);
    }
    @Test void activeMigrationSaveLoadContinuesIdentically() throws Exception {
        Simulation sim=new Simulation(42);Animal animal=null;
        outer:for(int y=100;y<3900;y+=25)for(int x=100;x<3900;x+=25) {
            if(sim.canSpawn(SpeciesType.RABBIT,x,y)&&sim.canSpawn(SpeciesType.GRASS,x+100,y)) {
                animal=(Animal)sim.spawn(SpeciesType.RABBIT,x,y).orElseThrow();sim.spawn(SpeciesType.GRASS,x+100,y);break outer;
            }
        }
        assertNotNull(animal);animal.consumeEnergy(35);animal.setBehavior(new MigrateBehavior());sim.advance(9.25);
        var data=animal.snapshot().animal().behavior();assertEquals("MIGRATE",data.type());assertTrue(data.children().getFirst().remaining()>0);
        var service=new SaveService(folder);service.save(1,sim);var restored=service.load(1);
        sim.advance(20);restored.advance(20);assertEquals(sim.snapshot("2026-12-03T00:00:00Z"),restored.snapshot("2026-12-03T00:00:00Z"));
    }
    @Test void newSpeciesUseHierarchyDietHabitatAndWeatherConfiguration() {
        var factory=new EntityFactory(new Random(42));
        Animal camel=(Animal)factory.create(SpeciesType.CAMEL,100,100),goat=(Animal)factory.create(SpeciesType.GOAT,100,100),bear=(Animal)factory.create(SpeciesType.POLAR_BEAR,100,100);
        assertTrue(camel instanceof Herbivore);assertTrue(goat instanceof Herbivore);assertTrue(bear instanceof Predator);
        assertEquals(Set.of(SpeciesType.SHRUB),camel.preyTypes());assertEquals(Set.of(SpeciesType.GRASS),goat.preyTypes());
        assertEquals(Set.of(SpeciesType.GOAT,SpeciesType.RABBIT),bear.preyTypes());
        assertEquals(Set.of(Biome.DESERT),camel.habitat());assertEquals(Set.of(Biome.TUNDRA,Biome.SNOW),bear.habitat());
        var grass=new Grass(20,100,100);var shrub=new Shrub(21,100,100);var grid=new SpatialGrid();grid.insert(camel);grid.insert(shrub);grid.insert(grass);
        camel.consumeEnergy(camel.maxEnergy()*.5);camel.prepareMovement(grid,.05);double before=camel.energy();
        camel.resolveActions(grid,new com.ecosphere.event.EventBus(),0);assertFalse(shrub.isAlive());assertTrue(grass.isAlive());assertTrue(camel.energy()>before);
        camel.applyWeather(WeatherType.DROUGHT);before=camel.energy();camel.update(1);assertEquals(camel.energyDrain()*camel.config().droughtTolerance(),before-camel.energy(),1e-9);
        var goatFood=new Grass(22,100,100);var goatGrid=new SpatialGrid();goatGrid.insert(goat);goatGrid.insert(goatFood);
        goat.consumeEnergy(60);goat.prepareMovement(goatGrid,.05);goat.resolveActions(goatGrid,new com.ecosphere.event.EventBus(),0);assertFalse(goatFood.isAlive());
        var preyGrid=new SpatialGrid();preyGrid.insert(bear);preyGrid.insert(goat);bear.consumeEnergy(120);
        for(int attempt=0;attempt<20&&goat.isAlive();attempt++){bear.update(bear.config().restDuration());bear.prepareMovement(preyGrid,.05);bear.resolveActions(preyGrid,new com.ecosphere.event.EventBus(),0);}
        assertEquals(DeathCause.EATEN,goat.deathCause());
        var mountain=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->Biome.MOUNTAIN);
        assertTrue(goat.canTraverse(mountain,100,100));assertFalse(camel.canTraverse(mountain,100,100));
        assertFalse(goat.config().acceptsHabitat(mountain,100,100));
        assertEquals(PopulationConfig.plantPeriod(),shrub.updatePeriodTicks());
    }
}
