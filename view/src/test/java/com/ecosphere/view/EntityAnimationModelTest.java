package com.ecosphere.view;
import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.entity.*;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.sim.Simulation;
import com.ecosphere.species.*;
import com.ecosphere.world.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Demonstrates view-only lifecycle testing through Observer snapshots and immutable presentation data. */
class EntityAnimationModelTest {
    private Simulation simulation() {
        var terrain=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->Biome.GRASSLAND);
        return new Simulation(terrain,new ChunkManager(terrain),new Random(42));
    }
    @Test void interpolatesFacesFromMovementPreservesFacingAndResetsAnimationOnStateChange() {
        var sim=simulation(); Rabbit rabbit=new Rabbit(1,100,100); sim.addEntity(rabbit);
        try(var model=new EntityAnimationModel(sim,species->.54)) {
            rabbit.beginTick(); rabbit.moveTo(98,100);
            var first=model.frames(.5,0,0).getFirst();
            assertEquals(99,first.x()); assertTrue(first.left());
            assertEquals(.1f,model.frames(.5,.1f,.1f).getFirst().time(),1e-6);
            rabbit.beginTick();
            assertTrue(model.frames(.5,.1f,.1f).getFirst().left());
            rabbit.transitionTo(AnimalState.FLEEING);
            assertEquals(0,model.frames(1,.1f,.1f).getFirst().time());
            rabbit.beginTick(); rabbit.moveTo(101,100);
            assertFalse(model.frames(1,0,0).getFirst().left());
        }
    }
    @Test void capturesDiedBeforeCoreRemovalEvenWithoutPriorRenderAndFadesAfterDeathPlayback() {
        var sim=simulation(); Rabbit rabbit=new Rabbit(1,100,101); sim.addEntity(rabbit);
        try(var model=new EntityAnimationModel(sim,species->.54)) {
            rabbit.die(DeathCause.EATEN); sim.advance(.05);
            assertTrue(sim.entities().isEmpty()); assertEquals(1,model.corpseCount());
            var corpse=model.frames(0,0,0).getFirst();
            assertEquals(100,corpse.x()); assertEquals(101,corpse.y()); assertEquals(AnimalState.DEAD,corpse.state());
            assertEquals(1,corpse.opacity());
            assertEquals(1,model.frames(0,0,.54f).getFirst().opacity(),1e-6);
            assertEquals(.5,model.frames(0,0,1).getFirst().opacity(),1e-6);
            assertTrue(model.frames(0,0,1.1f).isEmpty()); assertEquals(0,model.corpseCount());
        }
        assertEquals(0,sim.counts().get(SpeciesType.RABBIT));
    }
    @Test void closingUnsubscribesAndJuvenileScaleAndHungerComeFromReadOnlyCoreValues() {
        var sim=simulation(); Rabbit rabbit=new Rabbit(1,100,100); rabbit.initializeBaby(); sim.addEntity(rabbit);
        var model=new EntityAnimationModel(sim,species->.54);
        var first=model.frames(1,0,0).getFirst();
        assertTrue(first.baby()); assertTrue(first.hungry()); assertEquals(rabbit.size(),first.size());
        rabbit.update(10);
        assertTrue(model.frames(1,0,0).getFirst().size()>first.size());
        model.close(); rabbit.die(); sim.advance(.05); assertEquals(0,model.corpseCount());
    }
    @Test void definitionsHaveCompleteStateMappingsAndZoomIconsFadeContinuously() {
        for(var state:AnimalState.values()) {
            var def=AnimationDefinition.forState(state);
            assertTrue(def.frameCount()>=2 && def.frameCount()<=4);
            assertTrue(def.frameDuration()>0);
            assertEquals(state!=AnimalState.DEAD,def.looping());
        }
        assertEquals("walk",AnimationDefinition.forState(AnimalState.WANDERING).atlasName());
        assertEquals("run",AnimationDefinition.forState(AnimalState.FLEEING).atlasName());
        assertEquals("run",AnimationDefinition.forState(AnimalState.HUNTING).atlasName());
        assertEquals(1,AnimatedEntityRenderer.iconOpacity(.25f));
        assertEquals(0,AnimatedEntityRenderer.iconOpacity(2));
        assertTrue(AnimatedEntityRenderer.iconOpacity(.8f)>AnimatedEntityRenderer.iconOpacity(1));
    }
    @org.junit.jupiter.api.Test void publishedSleepStateIsImmutableAfterTheSourceChanges() {
        var sim=new com.ecosphere.sim.Simulation(42);var animal=(com.ecosphere.entity.Animal)sim.spawn(com.ecosphere.species.SpeciesType.RABBIT,2048,2048).orElseThrow();
        animal.transitionTo(com.ecosphere.entity.AnimalState.SLEEPING);
        try(var model=new EntityAnimationModel(sim,type->.5)) {
            model.acceptSnapshot(java.util.List.of(animal.presentationSnapshot()));animal.transitionTo(com.ecosphere.entity.AnimalState.WANDERING);
            org.junit.jupiter.api.Assertions.assertEquals(com.ecosphere.entity.AnimalState.SLEEPING,model.frames(1,0,0).getFirst().state());
        }
    }
}
