package com.ecosphere.sim;

import com.ecosphere.behavior.DrinkBehavior;
import com.ecosphere.entity.Animal;
import com.ecosphere.entity.AnimalState;
import com.ecosphere.species.*;
import com.ecosphere.world.WaterLookup;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Regression coverage for incomplete legacy Mementos and repairable dangling references. */
class SaveCompatibilityTest {
    private static final String TIME="2026-12-04T00:00:00Z";
    @TempDir private Path directory;
    private SaveService service() { return new SaveService(directory); }
    private Simulation world() {
        var simulation=new Simulation(42);
        simulation.spawn(SpeciesType.RABBIT,2048,2048).orElseThrow();
        simulation.spawn(SpeciesType.WOLF,2050,2048).orElseThrow();
        return simulation;
    }
    private JsonObject saved() throws Exception {
        service().save(1,world());
        return JsonParser.parseString(Files.readString(service().slotPath(1))).getAsJsonObject();
    }
    private Simulation load(JsonObject json) throws Exception {
        Files.writeString(service().slotPath(1),json.toString());
        return service().load(1);
    }
    @Test void allOldVersionsWithoutModernAnimalFieldsLoad() throws Exception {
        var base=saved();
        for(int version=1;version<=5;version++) {
            var json=base.deepCopy();json.addProperty("version",version);
            json.remove("social");json.remove("ecology");
            json.getAsJsonObject("population").getAsJsonObject("deaths").remove("DEHYDRATION");
            if(version==1)json.remove("lod");
            for(var entry:json.getAsJsonArray("entities")) {
                var entity=entry.getAsJsonObject();entity.remove("parentId");entity.remove("childCount");
                var animal=entity.getAsJsonObject("animal");animal.remove("needs");
                if(version<=2)animal.remove("avoidance");
                var children=animal.getAsJsonObject("behavior").getAsJsonArray("children");
                var legacy=new JsonArray();
                for(var child:children)if(Set.of("FLEE","HUNT","SEEK_FOOD","WANDER").contains(child.getAsJsonObject().get("type").getAsString()))legacy.add(child);
                animal.getAsJsonObject("behavior").add("children",legacy);
            }
            var restored=load(json);
            assertEquals(2,restored.entities().size(),"version "+version);
            assertEquals(6,restored.snapshot(TIME).version());
            assertEquals(0,restored.entities().getFirst().animal().orElseThrow().thirst());
            assertTrue(restored.snapshot(TIME).social().groups().isEmpty());
            assertTrue(restored.carcasses().isEmpty());
            assertDoesNotThrow(()->restored.advance(.1));
        }
    }
    @Test void nullAndMissingOptionalFieldsLoadWithDefaults() throws Exception {
        var json=saved();json.add("social",JsonNull.INSTANCE);json.remove("ecology");json.add("lod",JsonNull.INSTANCE);
        for(var item:json.getAsJsonArray("entities")) {
            var entity=item.getAsJsonObject();entity.add("weather",JsonNull.INSTANCE);entity.remove("parentId");
            var animal=entity.getAsJsonObject("animal");animal.add("needs",JsonNull.INSTANCE);animal.remove("avoidance");
            animal.add("behavior",JsonNull.INSTANCE);animal.add("steering",JsonNull.INSTANCE);animal.add("state",JsonNull.INSTANCE);
        }
        assertEquals(2,load(json).entities().size());
    }
    @Test void partiallyPresentNestedOptionalsAndEntireAnimalStateDefaultSafely() throws Exception {
        var json=saved();var first=json.getAsJsonArray("entities").get(0).getAsJsonObject();
        first.add("animal",JsonNull.INSTANCE);
        var second=json.getAsJsonArray("entities").get(1).getAsJsonObject().getAsJsonObject("animal");
        second.add("needs",new JsonObject());second.getAsJsonObject("needs").add("thirst",JsonNull.INSTANCE);
        second.add("avoidance",new JsonObject());second.add("steering",new JsonObject());
        var wander=second.getAsJsonObject("behavior").getAsJsonArray("children").asList().stream()
                .map(JsonElement::getAsJsonObject).filter(c->c.get("type").getAsString().equals("WANDER")).findFirst().orElseThrow();
        wander.remove("randomState");wander.add("children",JsonNull.INSTANCE);
        assertDoesNotThrow(()->load(json).advance(.1));
    }
    @Test void directSnapshotRestoreAlsoAcceptsNullAnimalAndNeeds() {
        var simulation=world();
        for(var entity:simulation.entities()) {
            var before=entity.snapshot();
            var incomplete=new SaveData.AnimalData(null,0,0,null,null,null,null,null);
            var data=new SaveData.EntityData(before.species(),before.id(),before.x(),before.y(),before.previousX(),before.previousY(),
                    before.age(),before.energy(),before.baby(),before.reproductionCooldown(),before.alive(),before.deathCause(),null,incomplete,0,0);
            assertDoesNotThrow(()->entity.restore(data,Map.of(entity.id(),entity)));
            assertEquals(AnimalState.WANDERING,entity.animal().orElseThrow().getState());
            var absent=new SaveData.EntityData(data.species(),data.id(),data.x(),data.y(),data.previousX(),data.previousY(),data.age(),
                    data.energy(),data.baby(),data.reproductionCooldown(),data.alive(),data.deathCause(),null,null,0,0);
            assertDoesNotThrow(()->entity.restore(absent,Map.of(entity.id(),entity)));
        }
        assertTrue(CarcassSystem.restore(null).bodies().isEmpty());
    }
    @Test void danglingTargetsParentsAndGroupMembersAreDropped() throws Exception {
        var json=saved();var entity=json.getAsJsonArray("entities").get(1).getAsJsonObject();entity.addProperty("parentId",999999);
        var animal=entity.getAsJsonObject("animal");animal.addProperty("foodTargetId",999999);
        animal.getAsJsonObject("avoidance").addProperty("goalId",999999);
        animal.getAsJsonObject("avoidance").addProperty("ignoredId",999999);
        // A valid group ID containing an absent leader/member must repair the references.
        json.getAsJsonObject("social").addProperty("nextId",2);
        var group=new JsonObject();group.addProperty("id",1);group.addProperty("kind","PACK");group.addProperty("leaderId",888);
        var ids=new JsonArray();ids.add(888);ids.add(entity.get("id"));group.add("members",ids);
        json.getAsJsonObject("social").getAsJsonArray("groups").add(group);
        // A second reference to an entirely unallocated herd is discarded.
        var dangling=group.deepCopy();dangling.addProperty("id",999);dangling.addProperty("kind","HERD");
        json.getAsJsonObject("social").getAsJsonArray("groups").add(dangling);
        var loaded=load(json);var wolf=loaded.entities().get(1).animal().orElseThrow();
        assertEquals(0,wolf.getParentId());assertEquals(0,wolf.snapshot().animal().foodTargetId());
        assertEquals(0,wolf.snapshot().animal().avoidance().goalId());assertEquals(0,wolf.snapshot().animal().avoidance().ignoredId());
        assertEquals(wolf,wolf.herd().leader());assertEquals(List.of(wolf),wolf.herd().members());
        assertEquals(1,loaded.snapshot(TIME).social().groups().size());
    }
    @Test void navigationMemoryRetainsPreviouslyAllocatedTargetsAfterTheirDeath() throws Exception {
        var json=saved();json.addProperty("nextEntityId",10);json.getAsJsonArray("usedIds").add(9);
        var navigation=json.getAsJsonArray("entities").get(0).getAsJsonObject().getAsJsonObject("animal").getAsJsonObject("avoidance");
        navigation.addProperty("goalId",9);navigation.addProperty("goalBest",12);navigation.addProperty("ignoredId",9);navigation.addProperty("ignoreTime",1);
        var restored=load(json).entities().getFirst().snapshot().animal().avoidance();
        assertEquals(9,restored.goalId());assertEquals(12,restored.goalBest());assertEquals(9,restored.ignoredId());assertEquals(1,restored.ignoreTime());
    }
    @Test void parentIdentityMustExistInAllocationHistoryButCanReferToADeadAncestor() throws Exception {
        var simulation=world();var factory=new EntityFactory();factory.restoreNextId(10);
        simulation.addEntity(factory.create(SpeciesType.RABBIT,2048,2048));service().save(1,simulation);
        var json=JsonParser.parseString(Files.readString(service().slotPath(1))).getAsJsonObject();
        var baby=json.getAsJsonArray("entities").get(2).getAsJsonObject();baby.addProperty("parentId",9);
        assertEquals(0,load(json).entities().get(2).getParentId());
        json.getAsJsonArray("usedIds").add(9);
        assertEquals(9,load(json).entities().get(2).getParentId());
    }
    @Test void presentationSnapshotPreservesAllocatedDeceasedParentIdentity() {
        var simulation=world();var parent=simulation.entities().getFirst();var factory=new EntityFactory();factory.restoreNextId(10);
        var child=factory.create(SpeciesType.RABBIT,2048,2048);parent.registerChild(child);simulation.addEntity(child);
        simulation.remove(parent);
        var presentation=Simulation.restore(simulation.presentationSnapshot());
        assertEquals(parent.id(),presentation.entityById(child.id()).getParentId());
    }
    @Test void absentStateOnADeadAnimalDefaultsToDead() throws Exception {
        var simulation=world();simulation.entities().getFirst().die(com.ecosphere.entity.DeathCause.EATEN);service().save(1,simulation);
        var json=JsonParser.parseString(Files.readString(service().slotPath(1))).getAsJsonObject();
        json.getAsJsonArray("entities").get(0).getAsJsonObject().getAsJsonObject("animal").add("state",JsonNull.INSTANCE);
        assertEquals(AnimalState.DEAD,load(json).entities().getFirst().animal().orElseThrow().getState());
    }
    @Test void corruptEntityFailsWithoutMutatingTheActiveWorld() throws Exception {
        var active=world();active.advance(.1);var before=active.snapshot(TIME);var json=saved();
        json.getAsJsonArray("entities").get(0).getAsJsonObject().addProperty("energy",-1);active.activateClock();
        assertThrows(SaveService.SaveException.class,()->load(json));
        assertEquals(before,active.snapshot(TIME));assertEquals(active.time(),WorldClock.getInstance().time());
        assertDoesNotThrow(()->active.advance(.05));
    }
    @Test void failedQueuedLoadLeavesWorldRunningAndCommandsContinue() throws Exception {
        var active=world();active.togglePause();var before=active.snapshot(TIME);
        var json=saved();json.getAsJsonArray("entities").get(0).getAsJsonObject().addProperty("energy",-1);
        Files.writeString(service().slotPath(1),json.toString());
        try(var runner=new SimulationRunner(active)) {
            var result=runner.submit(owned->{
                assertThrows(SaveService.SaveException.class,()->service().load(1));
                assertEquals(before,owned.snapshot(TIME));
            });
            runner.start();result.get(5,java.util.concurrent.TimeUnit.SECONDS);
            runner.submit(owned->{owned.togglePause();owned.advance(.5);owned.togglePause();assertEquals(.5,owned.time());})
                    .get(5,java.util.concurrent.TimeUnit.SECONDS);
            assertTrue(runner.isAlive());
        }
    }
    @Test void existingWorldAboveAReducedBalanceCapStillLoadsAndBlocksNewBirths() throws Exception {
        var json=saved();int grass=SpeciesConfig.forType(SpeciesType.GRASS).hardCap()+1;
        var template=new GsonBuilder().serializeNulls().create().toJsonTree(new Grass(3,2048,2048).snapshot()).getAsJsonObject();
        for(int i=0;i<grass;i++){var entity=template.deepCopy();entity.addProperty("id",i+3);json.getAsJsonArray("entities").add(entity);json.getAsJsonArray("usedIds").add(i+3);}
        json.addProperty("nextEntityId",grass+3);var population=json.getAsJsonObject("population");population.getAsJsonObject("counts").addProperty("GRASS",grass);population.addProperty("births",grass+2);
        var restored=load(json);assertEquals(grass,restored.counts().get(SpeciesType.GRASS));assertTrue(restored.spawn(SpeciesType.GRASS,2048,2048).isEmpty());
        var before=restored.snapshot(TIME);service().save(1,restored);assertEquals(before,service().load(1).snapshot(TIME));
    }
    @Test void currentRoundTripStillContinuesExactly() throws Exception {
        var straight=world();straight.advance(3.025);service().save(1,straight);var loaded=service().load(1);
        straight.advance(4);loaded.advance(4);assertEquals(straight.snapshot(TIME),loaded.snapshot(TIME));
    }
    @Test void savingOnTheExactTickDrinkingFinishesStillLoadsAndContinues() throws Exception {
        var simulation=new Simulation(42);var lookup=new WaterLookup(simulation.terrain());WaterLookup.Shore shore=null;
        outer:for(int y=128;y<4096;y+=256)for(int x=128;x<4096;x+=256) {
            var found=lookup.nearest(x,y,32);if(found.isPresent()){shore=found.get();break outer;}
        }
        assertNotNull(shore);var rabbit=new Rabbit(1,shore.x(),shore.y());simulation.addEntity(rabbit);rabbit.update(260);
        rabbit.setBehavior(new DrinkBehavior(false));rabbit.prepareMovement(simulation.spatialGrid(),.05);
        assertEquals(AnimalState.DRINKING,rabbit.getState());rabbit.update(10);
        assertEquals(0,rabbit.thirst());assertFalse(rabbit.snapshot().animal().needs().hasWaterTarget());
        service().save(1,simulation);var loaded=service().load(1);assertEquals(simulation.snapshot(TIME),loaded.snapshot(TIME));
        simulation.advance(.1);loaded.advance(.1);assertEquals(simulation.snapshot(TIME),loaded.snapshot(TIME));
    }
}
