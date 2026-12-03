package com.ecosphere.sim;

import com.ecosphere.behavior.Steering;
import com.ecosphere.entity.*;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.species.*;
import com.ecosphere.world.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Tests weather State determinism, spatial independence and polymorphic lifecycle modifiers. */
class WeatherSystemTest {
    private Simulation flat(long seed) {
        var terrain=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->Biome.GRASSLAND);
        return new Simulation(terrain,new ChunkManager(terrain),new Random(seed));
    }
    @Test void regionalStateIsSeededQueryOrderIndependentAndBiomeSuitable() {
        var a=new WeatherSystem(new Random(42));var b=new WeatherSystem(new Random(42));var c=new WeatherSystem(new Random(7));
        boolean differs=false,regional=false,changed=false;var seen=EnumSet.noneOf(WeatherType.class);
        WeatherType previous=null;
        for(int time=0;time<600;time+=15) {
            WorldClock.getInstance().setTime(time);a.update(WorldClock.getInstance());b.update(WorldClock.getInstance());c.update(WorldClock.getInstance());
            for(var biome:Biome.values())for(int region=0;region<8;region++) {
                var state=a.at(region*256,2048,biome);seen.add(state);
                b.at(4095,0,Biome.DESERT);assertEquals(state,b.at(region*256,2048,biome));
                differs|=state!=c.at(region*256,2048,biome);
                regional|=state!=a.at(4095,2048,biome);
                if(state==WeatherType.RAIN)assertTrue(Set.of(Biome.GRASSLAND,Biome.FOREST).contains(biome));
                if(state==WeatherType.SNOW)assertTrue(Set.of(Biome.TUNDRA,Biome.SNOW).contains(biome));
                if(state==WeatherType.DROUGHT)assertTrue(Set.of(Biome.DESERT,Biome.GRASSLAND).contains(biome));
            }
            var current=a.at(2048,2048,Biome.GRASSLAND);changed|=previous!=null && previous!=current;previous=current;
        }
        assertTrue(differs);assertTrue(regional);assertTrue(changed);assertEquals(EnumSet.allOf(WeatherType.class),seen);
        assertThrows(IllegalArgumentException.class,()->a.at(Double.NaN,0,Biome.FOREST));
    }
    @Test void grassRainGrowthDroughtLossAndSnowSuppressionAreConfigured() {
        Grass clear=new Grass(1,0,0),rain=new Grass(2,0,0),dry=new Grass(3,0,0),snow=new Grass(4,0,0);
        rain.applyWeather(WeatherType.RAIN);dry.applyWeather(WeatherType.DROUGHT);snow.applyWeather(WeatherType.SNOW);
        double initial=clear.energy();clear.update(10);rain.update(10);dry.update(10);snow.update(10);
        assertEquals(initial+10*clear.growthRate(),clear.energy());
        assertEquals(initial+10*rain.growthRate()*WeatherEffects.forType(WeatherType.RAIN).grassGrowth(),rain.energy());
        assertTrue(dry.energy()<initial);assertEquals(initial,snow.energy());
        assertFalse(dry.environmentAllowsReproduction());assertFalse(snow.environmentAllowsReproduction());
        dry.update(400);assertEquals(DeathCause.DROUGHT,dry.deathCause());
        Tree tree=new Tree(5,0,0);tree.applyWeather(WeatherType.DROUGHT);double energy=tree.energy();tree.update(10);assertTrue(tree.energy()>energy);
        assertThrows(IllegalArgumentException.class,()->new WeatherEffects(-1,1,1,1,1,0));
    }
    @Test void forcedSnowSlowsMovementAndIncreasesDrainStormReducesVisionAndDroughtDrainsHerbivores() {
        Simulation clear=flat(42),snow=flat(42);clear.forceWeather(WeatherType.CLEAR);snow.forceWeather(WeatherType.SNOW);
        Animal a=(Animal)clear.spawn(SpeciesType.RABBIT,100,100).orElseThrow();
        Animal b=(Animal)snow.spawn(SpeciesType.RABBIT,100,100).orElseThrow();
        a.setBehavior((self,p,dt)->new Steering(1,0,1));b.setBehavior((self,p,dt)->new Steering(1,0,1));
        clear.advance(1);snow.advance(1);
        assertEquals((a.x()-100)*WeatherEffects.forType(WeatherType.SNOW).animalSpeed(),b.x()-100,1e-9);
        assertTrue(b.energy()<a.energy());
        double vision=a.visionRadius();a.applyWeather(WeatherType.STORM);assertEquals(vision*.55,a.visionRadius());
        a.applyWeather(WeatherType.DROUGHT);double before=a.energy();a.update(1);assertEquals(before-a.energyDrain()*1.35,a.energy(),1e-9);
        snow.forceWeather(null);assertTrue(snow.forcedWeather().isEmpty());
        assertThrows(IllegalArgumentException.class,()->snow.weatherAt(-1,0));
    }
    @Test void forcePauseAndFramePartitionPreserveWeatherReplay() {
        Simulation a=flat(42),b=flat(42);a.populate();b.populate();
        a.advance(5);for(int i=0;i<100;i++)b.advance(.05);
        assertEquals(a.populationTracker().history(),b.populationTracker().history());
        for(int i=0;i<a.entities().size();i++){assertEquals(a.entities().get(i).x(),b.entities().get(i).x());assertEquals(a.entities().get(i).energy(),b.entities().get(i).energy());}
        var state=a.weatherAt(2048,2048);a.togglePause();a.advance(600);assertEquals(state,a.weatherAt(2048,2048));
    }
    @Test void frozenOrDryGrassCannotSpreadAndRecoversWhenWeatherClears() {
        for(var state:List.of(WeatherType.SNOW,WeatherType.DROUGHT)) {
            var sim=flat(42);sim.forceWeather(state);var grass=sim.spawn(SpeciesType.GRASS,100,100).orElseThrow();
            grass.update(20);grass.gainEnergy(grass.maxEnergy());
            assertFalse(grass.canReproduce());sim.advance(60);assertEquals(1,sim.counts().get(SpeciesType.GRASS));
            sim.forceWeather(WeatherType.CLEAR);sim.advance(.05);assertTrue(grass.environmentAllowsReproduction());
        }
    }
}
