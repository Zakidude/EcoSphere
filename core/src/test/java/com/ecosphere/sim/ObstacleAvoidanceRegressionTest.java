package com.ecosphere.sim;
import com.ecosphere.entity.*;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.species.*;
import com.ecosphere.world.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Reproduces blocked pursuit in a lake/mountain corner without combat obscuring navigation failures. */
class ObstacleAvoidanceRegressionTest {
    @Test void lakeAndMountainChaseHasAlmostNoStuckAnimalsOver2000Ticks() { runScenario(); }
    @Test void sameSeedsProduceIdenticalNavigationAndRecoveryMemory() { assertEquals(runScenario(),runScenario()); }
    private List<com.ecosphere.behavior.BehaviorKind> navigationProfile(Animal animal) {
        // Sleep is deliberate inactivity; this regression isolates obstacle navigation, not rest scheduling.
        return animal.config().behaviorOrder().stream().filter(kind->kind!=com.ecosphere.behavior.BehaviorKind.SLEEP).toList();
    }
    private List<SaveData.EntityData> runScenario() {
        var terrain=new TerrainGenerator((x,y)->
            (y>=105&&y<=108&&x>=80&&x<=115)||(x>=110&&x<=112&&y>=105&&y<=115) ? -1 :
            y>=110&&y<=113&&x>=80&&x<=110 ? 1 : 0,
            (x,y)->0,(x,y)->0,(e,m,t)->e<.35?Biome.OCEAN:e>.85?Biome.MOUNTAIN:Biome.GRASSLAND);
        var rabbit=new Rabbit(1,109.5,109.5);var wolf=new Wolf(2,104,100);
        rabbit.setBehavior(com.ecosphere.behavior.BehaviorProfiles.create(rabbit,new Random(42),navigationProfile(rabbit)));
        wolf.setBehavior(com.ecosphere.behavior.BehaviorProfiles.create(wolf,new Random(7),navigationProfile(wolf)));wolf.consumeEnergy(70);
        Animal[] animals={rabbit,wolf};var grid=new SpatialGrid();for(var a:animals)grid.insert(a);
        double[] startX={rabbit.x(),wolf.x()},startY={rabbit.y(),wolf.y()};boolean[] eligible={true,true};
        Set<Long> stuck=new HashSet<>();int stuckWindows=0;double[] furthest={0,0};double[] initialX=startX.clone(),initialY=startY.clone();
        // Navigation-only ticks deliberately omit eating/reproduction so a catch cannot hide a stuck prey.
        for(int tick=1;tick<=2000;tick++) {
            for(var a:animals){a.beginTick();a.prepareMovement(grid,.05);}
            for(var a:animals){a.update(.05);a.applyMovement(terrain,.05);grid.update(a);}
            for(int i=0;i<2;i++) {
                var a=animals[i];furthest[i]=Math.max(furthest[i],Math.hypot(a.x()-initialX[i],a.y()-initialY[i]));eligible[i]&=a.getState()!=AnimalState.EATING&&a.getState()!=AnimalState.RESTING;
                assertTrue(a.isAlive());assertEquals(Biome.GRASSLAND,terrain.tileAt((int)a.x(),(int)a.y()).biome());
                if(tick%100==0){if(eligible[i]&&Math.hypot(a.x()-startX[i],a.y()-startY[i])<.5){stuck.add(a.id());stuckWindows++;}
                    startX[i]=a.x();startY[i]=a.y();eligible[i]=true;}
            }
        }
        System.out.printf("2000 ticks: stuck animals=%d/2, stuck five-second windows=%d/40%n",stuck.size(),stuckWindows);
        assertEquals(0,stuck.size(),"Rabbit/wolf remained blocked at lake/mountain");
        System.out.println("Maximum excursions="+java.util.Arrays.toString(furthest)+" final="+rabbit.x()+","+rabbit.y()+" / "+wolf.x()+","+wolf.y());
        for(double distance:furthest)assertTrue(distance>10,"Resting must not mask a failure to escape");
        return List.of(rabbit.snapshot(),wolf.snapshot());
    }
}
