package com.ecosphere.sim;

import com.ecosphere.entity.*;
import com.ecosphere.event.*;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.sim.disaster.*;
import com.ecosphere.species.*;
import com.ecosphere.world.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Tests Command lifecycle, spatial hazards, exact seeded casualties and Observer notifications. */
class DisasterTest {
    private Simulation flat() {
        var terrain=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->Biome.GRASSLAND);
        var sim=new Simulation(terrain,new ChunkManager(terrain),new Random(42));sim.forceWeather(WeatherType.CLEAR);return sim;
    }
    @Test void wildfireSpreadsKillsOnlyPlantsInAreaAndAnimalsFlee() {
        var sim=flat();var inside=sim.spawn(SpeciesType.GRASS,100,100).orElseThrow();
        var outside=sim.spawn(SpeciesType.TREE,110,100).orElseThrow();
        var far=sim.spawn(SpeciesType.GRASS,200,100).orElseThrow();
        var animal=(Animal)sim.spawn(SpeciesType.RABBIT,105,100).orElseThrow();
        animal.setBehavior((self,p,dt)->new com.ecosphere.behavior.Steering(0,0,0));
        var fire=new Wildfire(sim,100,100);sim.triggerDisaster(fire);
        assertEquals(DeathCause.WILDFIRE,inside.deathCause());assertFalse(sim.entities().contains(inside));assertTrue(outside.isAlive());
        sim.advance(.05);assertTrue(animal.x()>105);assertEquals(AnimalState.FLEEING,animal.getState());
        sim.advance(3);assertEquals(DeathCause.WILDFIRE,outside.deathCause());assertTrue(far.isAlive());
        assertEquals(sim.entities().size(),sim.spatialGrid().size());
    }
    @Test void plagueUsesExactRoundedPercentageAndSeededVictimsMeteorUsesRadiusWhilePaused() {
        var a=flat();var b=flat();
        for(int i=0;i<20;i++){a.spawn(SpeciesType.RABBIT,100+i,100);b.spawn(SpeciesType.RABBIT,100+i,100);}
        a.spawn(SpeciesType.GRASS,100,100);b.spawn(SpeciesType.GRASS,100,100);
        a.triggerDisaster(new Plague(a,SpeciesType.RABBIT,.25));b.triggerDisaster(new Plague(b,SpeciesType.RABBIT,.25));
        assertEquals(15,a.counts().get(SpeciesType.RABBIT));assertEquals(5,a.populationTracker().deaths().get(DeathCause.PLAGUE));
        assertEquals(a.entities().stream().map(LivingThing::id).toList(),b.entities().stream().map(LivingThing::id).toList());
        assertEquals(1,a.counts().get(SpeciesType.GRASS));
        var safe=a.spawn(SpeciesType.TREE,200,200).orElseThrow();a.togglePause();a.triggerDisaster(new Meteor(a,100,100,30));
        assertEquals(List.of(safe),a.entities());assertTrue(a.activeDisasters().isEmpty());assertEquals(1,a.spatialGrid().size());
    }
    @Test void timedWeatherCommandsRestorePreviousWeatherAndPublishExactlyOnce() {
        var sim=flat();List<SimEvent> events=new ArrayList<>();sim.events().subscribe(events::add);
        var dry=new Drought(sim,1);var cold=new Blizzard(sim,.5);
        assertEquals(Disaster.Kind.DROUGHT,dry.kind());assertEquals(Disaster.Kind.BLIZZARD,cold.kind());
        assertThrows(IllegalStateException.class,()->dry.update(.1));
        sim.triggerDisaster(dry);assertEquals(WeatherType.DROUGHT,sim.weatherAt(100,100));
        sim.triggerDisaster(cold);assertEquals(WeatherType.SNOW,sim.weatherAt(100,100));
        sim.advance(.5);assertTrue(cold.isFinished());assertEquals(WeatherType.DROUGHT,sim.weatherAt(100,100));
        sim.advance(.5);assertTrue(dry.isFinished());assertEquals(WeatherType.CLEAR,sim.weatherAt(100,100));
        dry.update(10);assertTrue(sim.activeDisasters().isEmpty());assertEquals(4,events.size());
        assertEquals(List.of("Drought","Blizzard","Blizzard","Drought"),events.stream().map(SimEvent::disasterName).toList());
        assertEquals(.5,events.get(2).time(),1e-9);assertEquals(1,events.get(3).time(),1e-9);
        assertThrows(IllegalStateException.class,()->sim.triggerDisaster(dry));
        assertThrows(IllegalArgumentException.class,()->sim.triggerDisaster(new Drought(flat())));
        assertThrows(IllegalArgumentException.class,()->new Blizzard(sim,-1));
        assertThrows(IllegalArgumentException.class,()->new Plague(sim,SpeciesType.GRASS,2));
        assertThrows(IllegalArgumentException.class,()->new Meteor(sim,-1,0));
        assertThrows(IllegalArgumentException.class,()->new Wildfire(sim,Double.NaN,0));
    }
    @Test void instantCommandsPublishStartAndEndWithoutChangingPopulationCountersForNotifications() {
        var sim=flat();List<SimEvent> events=new ArrayList<>();sim.events().subscribe(events::add);
        var meteor=new Meteor(sim,100,100);sim.triggerDisaster(meteor);
        assertEquals(Disaster.Kind.METEOR,meteor.kind());assertEquals(Disaster.Kind.WILDFIRE,new Wildfire(sim,100,100).kind());
        assertEquals(Disaster.Kind.PLAGUE,new Plague(sim,SpeciesType.GRASS).kind());
        assertEquals(1,sim.populationTracker().disasterStarts().size());
        assertThrows(UnsupportedOperationException.class,()->sim.populationTracker().disasterStarts().clear());
        assertTrue(meteor.isFinished());assertEquals(2,events.size());
        assertEquals(SimEvent.Type.DISASTER_STARTED,events.getFirst().type());assertEquals(SimEvent.Type.DISASTER_ENDED,events.getLast().type());
        assertEquals(0,sim.populationTracker().births());
        assertThrows(IllegalArgumentException.class,()->SimEvent.disaster(SimEvent.Type.ATE,0,"bad"));
    }
}
