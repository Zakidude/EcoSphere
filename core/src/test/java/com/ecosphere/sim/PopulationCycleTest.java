package com.ecosphere.sim;
import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.species.*;
import com.ecosphere.world.ChunkManager;
import com.ecosphere.event.SimEvent;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Demonstrates deterministic Observer history verification and a ten-minute population balance regression. */
class PopulationCycleTest {
    private Simulation simulation(long seed) {
        var terrain=new TerrainGenerator(seed);
        var sim=new Simulation(terrain,new ChunkManager(terrain),new Random(seed));
        sim.populate(); return sim;
    }
    @Test void allSpeciesSurviveTenMinutesAndStayUnderHardCaps() {
        Simulation sim=simulation(42);
        sim.events().subscribe(event->{
            if(event.type()==SimEvent.Type.BORN) {
                var child=sim.entities().getLast();
                assertEquals(event.entityId(),child.id()); assertTrue(child.isBaby());
                assertTrue(child.habitat().contains(sim.terrain().tileAt((int)child.x(),(int)child.y()).biome()));
                assertTrue(child.x()>=0 && child.y()>=0 && child.x()<4096 && child.y()<4096);
                assertTrue(sim.counts().get(event.species())<=child.config().hardCap());
            }
            if(event.type()==SimEvent.Type.DIED) {
                assertTrue(sim.counts().get(event.species())>0,"Extinction: "+event.species()+" at "+event.time());
            }
        });
        System.out.println("Seed 42 population with default regional weather: Minute | Deer | Rabbit | Wolf | Fox | Grass | Tree");
        print(0,sim);
        for(int minute=1;minute<=10;minute++) {
            sim.advance(60);
            print(minute,sim);
            for(var type:SpeciesType.values()) {
                assertTrue(sim.counts().get(type)>0);
                assertTrue(sim.counts().get(type)<=SpeciesConfig.forType(type).hardCap());
            }
        }
        assertTrue(sim.populationTracker().births()>539);
        assertTrue(sim.populationTracker().meals()>0);
        assertEquals(61,sim.populationTracker().history().size());
    }
    private void print(int minute,Simulation sim) {
        System.out.print(minute);
        for(var type:SpeciesType.values()) { System.out.print(" | "+sim.counts().get(type)); }
        System.out.println();
    }
    @Test void sameSeedProducesIdenticalHistoryAndEvents() {
        Simulation a=simulation(42), b=simulation(42);
        List<SimEvent> first=new ArrayList<>(), second=new ArrayList<>();
        a.events().subscribe(first::add); b.events().subscribe(second::add);
        a.advance(600); b.advance(600);
        assertEquals(a.populationTracker().history(),b.populationTracker().history());
        assertEquals(first,second);
        assertEquals(a.populationTracker().deaths(),b.populationTracker().deaths());
    }
}
