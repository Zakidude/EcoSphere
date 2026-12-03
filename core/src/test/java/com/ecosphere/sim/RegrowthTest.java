package com.ecosphere.sim;
import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.entity.*;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.species.*;
import com.ecosphere.world.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Demonstrates spatially bounded spreading, habitat validation, and population hard limits. */
class RegrowthTest {
    private Simulation flat() {
        var terrain=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->Biome.GRASSLAND);
        return new Simulation(terrain,new ChunkManager(terrain),new Random(42));
    }
    @Test void eatenGrassIsReplacedByNearbySpreadingOnValidTiles() {
        Simulation sim=flat(); Grass parent=new Grass(1,2048,2048), eaten=new Grass(2,2049,2048);
        parent.update(parent.config().maturityAge()); parent.gainEnergy(parent.maxEnergy());
        sim.addEntity(parent); sim.addEntity(eaten); eaten.beEaten(); sim.advance(60);
        assertTrue(sim.counts().get(SpeciesType.GRASS)>1);
        assertEquals(1,sim.populationTracker().deaths().get(DeathCause.EATEN));
        assertFalse(sim.entities().contains(eaten));
        for(var child:sim.entities()) {
            assertTrue(child.habitat().contains(sim.terrain().tileAt((int)child.x(),(int)child.y()).biome()));
            assertTrue(child.x()>=0 && child.x()<4096 && child.y()>=0 && child.y()<4096);
        }
    }
    @Test void densityCapAndInvalidHabitatPreventBirthWithoutChargingEnergy() {
        Simulation sim=flat(); Grass parent=new Grass(1,2048,2048);
        parent.update(parent.config().maturityAge()); parent.gainEnergy(parent.maxEnergy()); sim.addEntity(parent);
        for(int i=2;i<=parent.config().densityCap();i++) { sim.addEntity(new Grass(i,2048,2048)); }
        double energy=parent.energy(); assertNull(parent.reproduce()); assertEquals(energy,parent.energy());
        var ocean=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->Biome.OCEAN);
        Simulation invalid=new Simulation(ocean,new ChunkManager(ocean),new Random(42));
        Grass stranded=new Grass(100,2048,2048); stranded.update(20); stranded.gainEnergy(100); invalid.addEntity(stranded);
        assertNull(stranded.reproduce()); assertEquals(1,invalid.entities().size());
    }
    @Test void hardCapAppliesToAllInsertionsAndOffspring() {
        Simulation sim=flat(); int cap=SpeciesConfig.forType(SpeciesType.GRASS).hardCap();
        for(int i=1;i<=cap;i++) { sim.addEntity(new Grass(i,1000+i%100,1000+i/100)); }
        assertThrows(IllegalStateException.class,()->sim.addEntity(new Grass(cap+1,1000,1000)));
        assertEquals(cap,sim.entities().size());
    }
}
