package com.ecosphere.sim;

import com.ecosphere.entity.*;
import com.ecosphere.sim.disaster.*;
import com.ecosphere.species.SpeciesType;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Demonstrates Memento round-trip, strict schema errors, atomic save behavior and exact resumed replay verification. */
class SaveServiceTest {
    private static final String TIME="2026-12-03T00:00:00Z";
    @TempDir private Path folder;
    private Simulation populated() {var sim=new Simulation(42);sim.populate();return sim;}
    private JsonObject json(Path path) throws Exception {return JsonParser.parseString(Files.readString(path)).getAsJsonObject();}
    private void write(Path path,JsonObject value) throws Exception {Files.writeString(path,value.toString());}
    @Test void roundTripIncludesAllSpeciesActionsClockRemainderWeatherDisastersAndHistory() throws Exception {
        var service=new SaveService(folder);var sim=populated();sim.advance(80.024);sim.setSpeed(2);sim.togglePause();
        sim.forceWeather(WeatherType.STORM);sim.triggerDisaster(new Drought(sim));sim.triggerDisaster(new Blizzard(sim));
        sim.triggerDisaster(new Wildfire(sim,2000,2000));
        SaveData before=sim.snapshot(TIME);service.save(2,sim);var loaded=service.load(2);
        assertEquals(before,loaded.snapshot(TIME));assertEquals(sim.time(),WorldClock.getInstance().time());
        assertTrue(loaded.isPaused());assertEquals(2,loaded.speed());assertEquals(3,loaded.activeDisasters().size());
        assertEquals(loaded.entities().size(),loaded.spatialGrid().size());assertEquals(0,loaded.chunks().loadedChunkCount());
        assertEquals(42,loaded.seed());assertEquals(loaded.entities().size(),loaded.counts().values().stream().mapToLong(Long::longValue).sum());
        var slots=service.slots();assertEquals(3,slots.size());assertFalse(slots.getFirst().exists());assertNotNull(slots.get(1).savedAt());assertEquals(80,slots.get(1).simTime());
        assertThrows(UnsupportedOperationException.class,()->before.entities().clear());assertThrows(IllegalArgumentException.class,()->service.slotPath(4));
        String text=Files.readString(service.slotPath(2));assertTrue(text.contains("\"version\": 3"));assertFalse(text.contains("permutation"));assertFalse(text.contains("chunks"));
    }
    @Test void savingAtTickNThenLoadingAndRunningMTicksIsBitForBitEquivalentIncludingFutureRandomCommands() throws Exception {
        var service=new SaveService(folder);var uninterrupted=populated();var split=populated();
        for(var sim:List.of(uninterrupted,split)) {
            sim.advance(40);sim.triggerDisaster(new Wildfire(sim,2048,2048));sim.triggerDisaster(new Drought(sim));
            sim.advance(10.023); // Save an in-progress fire and a nonzero accumulator, not just a clean tick.
        }
        SaveData before=split.snapshot(TIME);service.save(1,split);assertEquals(before,split.snapshot(TIME),"Saving must not consume RNG or mutate simulation");
        var resumed=service.load(1);assertEquals(before,resumed.snapshot(TIME));
        List<com.ecosphere.event.SimEvent> expected=new ArrayList<>(),actual=new ArrayList<>();
        uninterrupted.events().subscribe(expected::add);resumed.events().subscribe(actual::add);
        uninterrupted.advance(150);resumed.advance(150);
        for(var sim:List.of(uninterrupted,resumed)) {
            sim.triggerDisaster(new Plague(sim,SpeciesType.RABBIT));sim.forceWeather(WeatherType.SNOW);sim.advance(20);
            sim.forceWeather(null);sim.spawn(SpeciesType.RABBIT,2048,2048);sim.advance(10);
        }
        assertEquals(uninterrupted.snapshot(TIME),resumed.snapshot(TIME));assertEquals(expected,actual);
        assertEquals(uninterrupted.populationTracker().history(),resumed.populationTracker().history());
    }
    @Test void rejectsUnknownVersionsMissingFieldsWrongTypesCorruptRngAndInvalidLifecyclesWithoutChangingClock() throws Exception {
        var service=new SaveService(folder);var sim=populated();sim.advance(2);Path path=service.slotPath(1);service.save(1,sim);
        JsonObject original=json(path),changed=original.deepCopy();changed.addProperty("version",999);write(path,changed);
        assertTrue(assertThrows(SaveService.SaveException.class,()->service.load(1)).getMessage().contains("Unsupported save version 999"));
        changed=original.deepCopy();changed.remove("accumulator");write(path,changed);assertCorrupt(service);
        changed=original.deepCopy();changed.addProperty("ticks","40");write(path,changed);assertCorrupt(service);
        changed=original.deepCopy();changed.addProperty("randomState","not a random stream");write(path,changed);assertCorrupt(service);
        changed=original.deepCopy();changed.getAsJsonArray("entities").get(0).getAsJsonObject().addProperty("age",-1);write(path,changed);assertCorrupt(service);
        changed=original.deepCopy();changed.getAsJsonArray("entities").get(0).getAsJsonObject().addProperty("species","ALIEN");write(path,changed);assertCorrupt(service);
        assertEquals(2,WorldClock.getInstance().time(),"Failed loads must preserve the active clock");
        assertNotNull(service.slots().getFirst().error());
    }
    private void assertCorrupt(SaveService service) {assertTrue(assertThrows(SaveService.SaveException.class,()->service.load(1)).getMessage().contains("Corrupt save"));}
    @Test void olderSavesMigrateToFreshNavigationMemoryWithoutChangingTheirOtherState() throws Exception {
        var service=new SaveService(folder);var sim=populated();service.save(1,sim);var original=json(service.slotPath(1));
        for(int version:List.of(1,2)) {
            var old=original.deepCopy();old.addProperty("version",version);if(version==1)old.remove("lod");
            for(var entity:old.getAsJsonArray("entities")) {
                var animal=entity.getAsJsonObject().get("animal");if(!animal.isJsonNull())animal.getAsJsonObject().remove("avoidance");
            }
            write(service.slotPath(1),old);assertEquals(sim.snapshot(TIME),service.load(1).snapshot(TIME));
        }
    }
    @Test void missingTruncatedNonJsonAndWriteErrorsAreClearAndExistingSaveSurvivesFailedCapture() throws Exception {
        var service=new SaveService(folder);assertTrue(assertThrows(SaveService.SaveException.class,()->service.load(1)).getMessage().contains("not found"));
        for(String text:List.of("", "not json", "{\"version\":1", "{}", "{\"version\":1} trailing")) {
            Files.writeString(service.slotPath(1),text);assertThrows(SaveService.SaveException.class,()->service.load(1));
        }
        var sim=populated();service.save(1,sim);String saved=Files.readString(service.slotPath(1));
        ((Animal)sim.entities().getFirst()).setBehavior((self,p,dt)->new com.ecosphere.behavior.Steering(0,0,0));
        assertTrue(assertThrows(SaveService.SaveException.class,()->service.save(1,sim)).getMessage().contains("custom behavior"));
        assertEquals(saved,Files.readString(service.slotPath(1)));assertDoesNotThrow(()->service.load(1));
        Path blocker=folder.resolve("file-not-folder");Files.writeString(blocker,"occupied");
        assertTrue(assertThrows(SaveService.SaveException.class,()->new SaveService(blocker).save(1,populated())).getMessage().contains("Could not save"));
        try(var files=Files.list(folder)) {assertTrue(files.noneMatch(p->p.getFileName().toString().endsWith(".tmp")));}
    }
    @Test void randomMementoPreservesGaussianCacheAndRejectsOtherSerializedTypes() {
        Random random=new Random(42);random.nextGaussian();var restored=RandomState.restore(RandomState.capture(random));
        assertEquals(random.nextGaussian(),restored.nextGaussian());for(int i=0;i<100;i++)assertEquals(random.nextLong(),restored.nextLong());
        assertThrows(IllegalArgumentException.class,()->RandomState.restore("bad"));
        assertThrows(IllegalArgumentException.class,()->RandomState.restore(Base64.getEncoder().encodeToString(new byte[]{1,2,3})));
        assertThrows(IllegalArgumentException.class,()->RandomState.capture(new Random(42){private static final long serialVersionUID=1;}));
    }
    @Test void timedEatingAndFailedHuntActionsAndSwappedStrategiesResumeWithoutResetting() throws Exception {
        var service=new SaveService(folder);boolean eating=false,resting=false;
        for(int seed=0;seed<8;seed++) {
            var sim=new Simulation(42);double x=0,y=0;
            search:for(int row=32;row<4096;row+=32)for(int col=32;col<4096;col+=32)
                if(sim.canSpawn(SpeciesType.RABBIT,col,row)){x=col;y=row;break search;}
            Animal wolf=(Animal)sim.spawn(SpeciesType.WOLF,x,y).orElseThrow();
            wolf.configureBehavior(new Random(seed));wolf.setBehavior(new com.ecosphere.behavior.HuntBehavior());wolf.consumeEnergy(100);
            sim.spawn(SpeciesType.RABBIT,x,y);sim.advance(.05);
            eating|=wolf.getState()==AnimalState.EATING;resting|=wolf.getState()==AnimalState.RESTING;
            assertTrue(wolf.snapshot().animal().actionRemaining()>0);
            service.save(1,sim);var loaded=service.load(1);assertEquals(sim.snapshot(TIME),loaded.snapshot(TIME));
            sim.advance(3);loaded.advance(3);assertEquals(sim.snapshot(TIME),loaded.snapshot(TIME));
        }
        assertTrue(eating);assertTrue(resting);
    }
}
