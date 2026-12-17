package com.ecosphere.sim;
import com.ecosphere.entity.*;
import com.ecosphere.behavior.*;
import com.ecosphere.species.*;
import com.ecosphere.gen.*;
import com.ecosphere.world.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
/** Tests physiological State transitions, aggregate invariants, data-driven Composite priority and Mementos. */
class NeedsAndSocialTest {
    @TempDir java.nio.file.Path folder;
    private TerrainGenerator coast() { return new TerrainGenerator((x,y)->x<100?-1:1,(x,y)->0,(x,y)->0,(e,m,t)->e<.5?Biome.OCEAN:Biome.GRASSLAND); }
    private Animal animal(SpeciesType type,long id,double x,double y) {var e=new EntityFactory(new Random(42));e.reserveIdsThrough(id-1);return (Animal)e.create(type,x,y);}
    @Test void shorelineCacheChoosesClosestAdjacentLandAndIsReused() {
        var lookup=new WaterLookup(coast());var shore=lookup.nearest(120,100,32).orElseThrow();assertEquals(100.5,shore.x());assertTrue(Math.abs(shore.y()-100)<=.5);
        int cached=lookup.cachedChunkCount();assertEquals(shore,lookup.nearest(120,100,32).orElseThrow());assertEquals(cached,lookup.cachedChunkCount());
        assertTrue(lookup.nearest(500,500,5).isEmpty());assertThrows(IllegalArgumentException.class,()->lookup.nearest(0,0,-1));
    }
    @Test void thirstRisesFasterInDesertDroughtAndDrinkingRestoresItWithoutEnteringWater() {
        var terrain=coast();var rabbit=animal(SpeciesType.RABBIT,1,120,100);rabbit.configureTerrain(terrain);rabbit.configureWaterLookup(new WaterLookup(terrain));
        double before=rabbit.thirst();rabbit.update(260);assertTrue(rabbit.thirst()>before);var grid=new SpatialGrid();grid.insert(rabbit);
        var drink=new DrinkBehavior(false);assertNotNull(drink.decide(rabbit,new Perception(rabbit,grid),.05));
        var point=rabbit.waterDestination().orElseThrow();rabbit.moveTo(point.x(),point.y());rabbit.setBehavior(drink);rabbit.prepareMovement(grid,.05);assertEquals(AnimalState.DRINKING,rabbit.getState());
        before=rabbit.thirst();rabbit.update(2);assertTrue(rabbit.thirst()<before);assertNotEquals(Biome.OCEAN,terrain.tileAt((int)rabbit.x(),(int)rabbit.y()).biome());
        var dry=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->Biome.DESERT);
        var normal=animal(SpeciesType.RABBIT,2,120,100);var camel=animal(SpeciesType.CAMEL,2,120,100);normal.configureTerrain(dry);camel.configureTerrain(dry);normal.applyWeather(WeatherType.DROUGHT);camel.applyWeather(WeatherType.DROUGHT);
        double n=normal.thirst(),c=camel.thirst();normal.update(30);camel.update(30);assertTrue(normal.thirst()-n>camel.thirst()-c);
        assertEquals(normal.needs().thirstRate()*normal.needs().desertMultiplier()*normal.needs().droughtMultiplier()*30,normal.thirst()-n,1e-10);
    }
    @Test void severeThirstEventuallyCausesDehydrationEvenWhenEnergyIsReplenished() {
        var rabbit=animal(SpeciesType.RABBIT,1,200,200);
        for(int i=0;i<700&&rabbit.isAlive();i++){rabbit.gainEnergy(rabbit.maxEnergy());rabbit.update(1);}
        assertEquals(DeathCause.DEHYDRATION,rabbit.deathCause());
    }
    @Test void diurnalAnimalsSleepAtNightAndWakeForClosePredatorsWhileWolvesRestByDay() {
        var grid=new SpatialGrid();var rabbit=animal(SpeciesType.RABBIT,1,100,100);grid.insert(rabbit);WorldClock.getInstance().setTime(80);
        rabbit.prepareMovement(grid,.05);assertEquals(AnimalState.SLEEPING,rabbit.getState());assertEquals(rabbit.config().vision()*rabbit.needs().sleepVisionMultiplier(),rabbit.visionRadius());
        double energy=rabbit.energy();rabbit.update(1);assertEquals(rabbit.energyDrain()*rabbit.needs().sleepDrainMultiplier(),energy-rabbit.energy(),1e-9);
        var wolf=animal(SpeciesType.WOLF,2,104,100);grid.insert(wolf);rabbit.prepareMovement(grid,.05);assertEquals(AnimalState.FLEEING,rabbit.getState());
        WorldClock.getInstance().setTime(20);var lone=new SpatialGrid();lone.insert(wolf);wolf.prepareMovement(lone,.05);assertEquals(AnimalState.SLEEPING,wolf.getState());
    }
    @Test void herdLeaderSuccessionAndSharedThreatMakeMembersOutsideVisionFleeTogether() {
        var leader=animal(SpeciesType.DEER,1,100,100);leader.update(10);var next=animal(SpeciesType.DEER,2,160,100);next.update(5);var youngest=animal(SpeciesType.DEER,3,130,100);
        var herd=new Herd(1);herd.add(leader);herd.add(next);herd.add(youngest);assertSame(leader,herd.leader());
        var grid=new SpatialGrid();for(var e:List.of(leader,next,youngest,animal(SpeciesType.WOLF,4,175,100)))grid.insert(e);
        herd.refresh(grid);assertTrue(new Perception(leader,grid).predators().isEmpty());
        assertNotNull(new FleeBehavior().decide(leader,new Perception(leader,grid),.05));assertEquals(AnimalState.FLEEING,leader.getState());
        leader.die();assertSame(next,herd.leader());assertThrows(UnsupportedOperationException.class,()->herd.members().clear());
        assertNotNull(new HerdBehavior().decide(youngest,new Perception(youngest,grid),.05));
    }
    @Test void packsSurroundPreyAndShareSuccessfulKillsWithNearbyMembers() {
        var a=animal(SpeciesType.WOLF,1,100,100);var b=animal(SpeciesType.WOLF,2,101,100);var c=animal(SpeciesType.WOLF,3,102,100);
        var pack=new Pack(1);for(var member:List.of(a,b,c)){member.consumeEnergy(100);pack.add(member);}
        var food=new Rabbit(10,101,100);var far=new Rabbit(11,150,100);
        assertFalse(Arrays.equals(pack.approach(a,far),pack.approach(b,far)));
        var grid=new SpatialGrid();for(var e:List.of(a,b,c,food))grid.insert(e);pack.refresh(grid);assertSame(food,pack.target());
        double beforeB=b.energy(),beforeC=c.energy();
        for(int attempt=0;attempt<20&&food.isAlive();attempt++){a.update(a.config().restDuration());a.pursueFood(food);a.resolveActions(grid,new com.ecosphere.event.EventBus(),0);}
        assertEquals(DeathCause.EATEN,food.deathCause());assertEquals(food.maxEnergy()*food.config().foodYield()/3,b.energy()-beforeB,1e-9);assertEquals(b.energy()-beforeB,c.energy()-beforeC,1e-9);
        assertNotNull(new PackBehavior().snapshot());
    }
    @Test void profilePriorityIsOrderedDataAndCanBeSwappedAtRuntime() {
        var self=animal(SpeciesType.DEER,1,100,100);var types=self.config().behaviorOrder();assertEquals(List.of(BehaviorKind.values()),types);
        var data=BehaviorProfiles.create(self,new Random(42),types).snapshot();assertEquals(List.of("FLEE","URGENT_DRINK","SEEK_FOOD","SCAVENGE","DRINK","SLEEP","HERD","MIGRATE","WANDER"),data.children().stream().map(SaveData.BehaviorData::type).toList());
        assertEquals(data,BehaviorStrategy.restore(data).snapshot());
        self.setBehavior(BehaviorProfiles.create(self,new Random(42),List.of(BehaviorKind.SLEEP)));WorldClock.getInstance().setTime(80);self.prepareMovement(new SpatialGrid(),.05);assertEquals(AnimalState.SLEEPING,self.getState());
    }
    @Test void saveLoadRestoresGroupsNeedsSleepAncestryAndExactContinuation() throws Exception {
        var sim=new Simulation(42);sim.populate();var first=sim.entities().stream().flatMap(e->e.animal().stream()).filter(a->a.species()==SpeciesType.DEER).findFirst().orElseThrow();
        first.update(100);first.gainEnergy(first.maxEnergy());var child=first.reproduce();assertNotNull(child);assertEquals(first.id(),child.getParentId());assertEquals(1,first.childCount());
        first.transitionTo(AnimalState.SLEEPING);var before=sim.snapshot("2026-12-04T00:00:00Z");assertFalse(before.social().groups().isEmpty());assertTrue(before.social().groups().stream().anyMatch(g->g.kind()==SpeciesConfig.SocialKind.PACK));
        var saves=new SaveService(folder);saves.save(1,sim);var restored=saves.load(1);assertEquals(before,restored.snapshot("2026-12-04T00:00:00Z"));
        sim.advance(2);restored.advance(2);assertEquals(sim.snapshot("2026-12-04T00:00:00Z"),restored.snapshot("2026-12-04T00:00:00Z"));
    }
    @Test void socialRecruitmentIsSeedIndependentStableAndPackSizesStayThreeToSix() {
        var entities=new ArrayList<LivingThing>();var grid=new SpatialGrid();for(int i=1;i<=7;i++){var a=animal(SpeciesType.WOLF,i,100+i,100);entities.add(a);grid.insert(a);}
        var social=new SocialSystem();social.recruit(entities,grid);assertEquals(1,social.groups().size());assertEquals(6,social.groups().getFirst().members().size());
        var byId=new HashMap<Long,LivingThing>();entities.forEach(e->byId.put(e.id(),e));var data=social.snapshot();
        for(var group:List.copyOf(social.groups()))for(var member:List.copyOf(group.members()))group.remove(member);
        assertEquals(data,SocialSystem.restore(data,byId).snapshot());
    }
    @Test void urgentDrinkBeatsFoodWhileOrdinaryThirstYieldsToFood() {
        var terrain=coast();WorldClock.getInstance().setTime(0);
        for(int elapsed:new int[]{300,410}) {
            var self=animal(SpeciesType.RABBIT,1,120,100);self.configureTerrain(terrain);self.configureWaterLookup(new WaterLookup(terrain));self.update(elapsed);
            var grid=new SpatialGrid();grid.insert(self);grid.insert(new Grass(2,125,100));self.prepareMovement(grid,.05);
            assertEquals(elapsed==410,self.headingX()<0);
            if(elapsed==300)assertEquals(AnimalState.HUNTING,self.getState());
        }
    }
    @Test void activeDrinkingDestinationAndNeedTimersRoundTripExactly() throws Exception {
        var sim=new Simulation(42);var lookup=new WaterLookup(sim.terrain());WaterLookup.Shore point=null;
        outer:for(int y=128;y<4096;y+=256)for(int x=128;x<4096;x+=256){var found=lookup.nearest(x,y,32);if(found.isPresent()){point=found.get();break outer;}}
        assertNotNull(point);var rabbit=animal(SpeciesType.RABBIT,1,point.x(),point.y());sim.addEntity(rabbit);rabbit.update(260);rabbit.setBehavior(new DrinkBehavior(false));rabbit.prepareMovement(sim.spatialGrid(),.05);assertEquals(AnimalState.DRINKING,rabbit.getState());
        var saves=new SaveService(folder);saves.save(1,sim);var loaded=saves.load(1);sim.advance(1);loaded.advance(1);
        assertEquals(sim.snapshot("2026-12-04T00:00:00Z"),loaded.snapshot("2026-12-04T00:00:00Z"));
    }
    @Test void versionFourUpgradesNeedsAndBuiltinProfilesWithoutResettingWanderRandom() throws Exception {
        var sim=new Simulation(42);sim.populate();var saves=new SaveService(folder);saves.save(1,sim);
        var json=com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(saves.slotPath(1))).getAsJsonObject();json.addProperty("version",4);json.remove("social");json.getAsJsonObject("population").getAsJsonObject("deaths").remove("DEHYDRATION");
        for(var entry:json.getAsJsonArray("entities")) {
            var e=entry.getAsJsonObject();e.remove("parentId");e.remove("childCount");var a=e.get("animal");if(a.isJsonNull())continue;
            var animal=a.getAsJsonObject();animal.remove("needs");var children=animal.getAsJsonObject("behavior").getAsJsonArray("children");
            for(int index=children.size()-1;index>=0;index--)if(Set.of("URGENT_DRINK","DRINK","SLEEP","HERD","PACK").contains(children.get(index).getAsJsonObject().get("type").getAsString()))children.remove(index);
        }
        java.nio.file.Files.writeString(saves.slotPath(1),json.toString());var restored=saves.load(1);assertEquals(6,restored.snapshot("2026-12-04T00:00:00Z").version());
        for(int index=0;index<sim.entities().size();index++) {
            var old=sim.entities().get(index).snapshot().animal();var current=restored.entities().get(index).snapshot().animal();if(old==null)continue;
            assertEquals(0,current.needs().thirst());assertEquals(old.behavior().children().stream().filter(c->c.type().equals("WANDER")).findFirst(),current.behavior().children().stream().filter(c->c.type().equals("WANDER")).findFirst());
            assertTrue(current.behavior().children().stream().anyMatch(c->c.type().equals("SLEEP")));
        }
        assertThrows(IllegalArgumentException.class,()->new SpeciesConfig.Needs(-1,false,SpeciesConfig.SocialKind.NONE));
    }
}
