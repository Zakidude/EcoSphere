package com.ecosphere.behavior;
import com.ecosphere.entity.*;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.species.Rabbit;
import com.ecosphere.world.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Verifies Decorator delegation, sampled path safety, corner response and immutable navigation memory. */
class ObstacleAvoidanceTest {
    private TerrainGenerator terrain(NoiseGeneratorStub noise) {
        return new TerrainGenerator(noise::sample,(x,y)->0,(x,y)->0,(e,m,t)->e<.35?Biome.OCEAN:Biome.GRASSLAND);
    }
    /** Test fixture abstraction keeps obstacle geometry independent of production terrain classification. */
    private interface NoiseGeneratorStub {double sample(double x,double y);}
    @Test void decoratorsApplyWrappedResultAndTurnAlongAFreeRayAtWater() {
        var rabbit=new Rabbit(1,9.8,10);int[] calls={0};
        var avoid=new ObstacleAvoidance((self,t,d,dt)->{calls[0]++;return new Steering(1,0,1);});
        var land=terrain((x,y)->0);assertEquals(new Steering(1,0,1),avoid.apply(rabbit,land,new Steering(0,1,1),.05));assertEquals(1,calls[0]);
        var wall=terrain((x,y)->x>=10 && x<12 ? -1:0);
        var result=avoid.apply(rabbit,wall,new Steering(1,0,1),.05);
        assertTrue(Math.abs(result.dy())>.5);assertTrue(ObstacleAvoidance.walkable(wall,rabbit.x()+result.dx(),rabbit.y()+result.dy()));
    }
    @Test void fullyCorneredPreyRestsInsteadOfJitteringAndBoundsAreForbidden() {
        var rabbit=new Rabbit(2,10.5,10.5);var isolated=terrain((x,y)->x>=10&&x<11&&y>=10&&y<11?0:-1);
        var avoid=new ObstacleAvoidance(SteeringProcessor.identity());
        var result=avoid.apply(rabbit,isolated,new Steering(1,0,1),.05);
        // Some backward room may exist, but no ray can leave this island for water.
        assertEquals(0,result.speedFactor());assertEquals(AnimalState.RESTING,rabbit.getState());
        assertFalse(ObstacleAvoidance.walkable(isolated,-1,10));assertFalse(ObstacleAvoidance.walkable(isolated,4096,10));
        var noSpace=terrain((x,y)->-1);result=avoid.apply(rabbit,noSpace,new Steering(1,0,1),.05);
        assertEquals(0,result.speedFactor());assertEquals(AnimalState.RESTING,rabbit.getState());
    }
    @Test void recoveryMemoryRestoresExactlyAndUsesNoRandomState() {
        var rabbit=new Rabbit(1,9.8,10);var wall=terrain((x,y)->x>=10&&x<12?-1:0);
        var first=new ObstacleAvoidance(SteeringProcessor.identity());
        for(int i=0;i<50;i++)first.apply(rabbit,wall,new Steering(1,0,1),.05);
        var second=new ObstacleAvoidance(SteeringProcessor.identity());second.restore(first.snapshot());
        assertEquals(first.snapshot(),second.snapshot());
        assertEquals(first.apply(rabbit,wall,new Steering(1,0,1),.05),second.apply(rabbit,wall,new Steering(1,0,1),.05));
        assertEquals(first.snapshot(),second.snapshot());
    }
    @Test void blockedFoodIsTemporarilyIgnoredWhileWanderingStaysOnLand() {
        var rabbit=new Rabbit(1,9.8,10);rabbit.configureBehavior(new java.util.Random(42));rabbit.consumeEnergy(40);
        rabbit.setBehavior(new PriorityBehavior(java.util.List.of(new SeekFoodBehavior(),new WanderBehavior(new java.util.Random(42)))));
        var food=new com.ecosphere.species.Grass(2,14,10);var grid=new SpatialGrid();grid.insert(rabbit);grid.insert(food);
        var wall=terrain((x,y)->x>=10&&x<12?-1:0);boolean ignored=false;
        for(int i=0;i<300;i++) {
            rabbit.prepareMovement(grid,.05);rabbit.applyMovement(wall,.05);grid.update(rabbit);
            ignored|=rabbit.ignoresTarget(food.id());assertTrue(ObstacleAvoidance.walkable(wall,rabbit.x(),rabbit.y()));
        }
        assertTrue(ignored);assertFalse(rabbit.ignoresTarget(999));
    }
}
