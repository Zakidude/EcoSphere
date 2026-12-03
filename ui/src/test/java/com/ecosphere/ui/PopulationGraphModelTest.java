package com.ecosphere.ui;
import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.sim.*;
import com.ecosphere.species.SpeciesType;
import com.ecosphere.world.*;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Demonstrates Observer invalidation, immutable graph data, scaling, and a bounded simulation-time axis. */
class PopulationGraphModelTest {
    private Simulation simulation() {
        var terrain=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->Biome.GRASSLAND);
        return new Simulation(terrain,new ChunkManager(terrain),new Random(42));
    }
    @Test void eventsRefreshCurrentCountsEvenWhilePausedAndAutoscaleWithoutMutatingSnapshots() {
        Simulation sim=simulation();sim.togglePause();
        try(var model=new PopulationGraphModel(sim)) {
            var before=model.data();assertEquals(0,before.samples().getLast().counts().get(SpeciesType.GRASS));
            for(int i=0;i<15;i++)sim.spawn(SpeciesType.GRASS,100,100);
            var after=model.data();assertEquals(15,after.samples().getLast().counts().get(SpeciesType.GRASS));
            assertTrue(after.maximum()>before.maximum());
            assertEquals(0,before.samples().getLast().counts().get(SpeciesType.GRASS));
            assertThrows(UnsupportedOperationException.class,()->after.samples().clear());
            sim.remove(sim.entities().getFirst());assertEquals(14,model.data().samples().getLast().counts().get(SpeciesType.GRASS));
        }
    }
    @Test void showsOnlyLastTenMinutesPlusOneBoundarySampleAndUpdatesWithoutEvents() {
        Simulation sim=simulation();
        try(var model=new PopulationGraphModel(sim)) {
            model.data();sim.advance(700);var data=model.data();
            assertEquals(100,data.start());assertEquals(700,data.end());
            assertTrue(data.samples().size()<=63);assertTrue(data.samples().getFirst().time()>=90);
            assertEquals(700,data.samples().getLast().time());
        }
    }
    @Test void closeDetachesObserverSubscription() {
        Simulation sim=simulation();var model=new PopulationGraphModel(sim);var before=model.data();model.close();
        sim.spawn(SpeciesType.RABBIT,100,100);assertSame(before,model.data());
    }
    @Test void disasterCommandsInvalidatePausedGraphAndMarkersFollowTheVisibleTimeWindow() {
        Simulation sim=simulation();
        try(var model=new PopulationGraphModel(sim)) {
            assertTrue(model.data().disasters().isEmpty());
            sim.togglePause();sim.triggerDisaster(new com.ecosphere.sim.disaster.Meteor(sim,100,100));
            assertEquals(1,model.data().disasters().size());assertEquals("Meteor",model.data().disasters().getFirst().disasterName());
            assertThrows(UnsupportedOperationException.class,()->model.data().disasters().clear());
            sim.togglePause();sim.advance(601);assertTrue(model.data().disasters().isEmpty());
        }
    }
}
