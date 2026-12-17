package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
import com.ecosphere.sim.SaveData;
import com.ecosphere.species.SpeciesConfig;
import java.util.*;
/** Demonstrates Strategy with Memento: persistent food-scarcity timers and a far migration waypoint. */
public final class MigrateBehavior implements BehaviorStrategy {
    private double missingFood,targetX,targetY,travelRemaining;
    @Override public void observe(Animal self,Perception perception,double dt) {
        if(!self.isAlive() || self.energy()>=self.maxEnergy()*MigrationConfig.energyFraction() || !perception.prey().isEmpty()) {
            missingFood=0;travelRemaining=0;return;
        }
        missingFood+=dt;travelRemaining=Math.max(0,travelRemaining-dt);
    }
    @Override public Steering decide(Animal self,Perception perception,double dt) {
        double wait=MigrationConfig.missingFoodSeconds()+Math.floorMod(self.id(),MigrationConfig.retryStaggerTicks())*MigrationConfig.tickSeconds();
        if(missingFood<wait || self.navigationTerrain()==null)return null;
        if(travelRemaining==0) {
            var food=perception.migrationFood(self,MigrationConfig.searchRadius());
            if(food.isPresent()) { targetX=food.get().x();targetY=food.get().y();travelRemaining=MigrationConfig.travelSeconds(); }
            else {
                var terrain=self.navigationTerrain();
                for(int i=0;i<MigrationConfig.habitatProbes();i++) {
                    double angle=(i+(self.id()%MigrationConfig.habitatProbes()))*Math.PI*2/MigrationConfig.habitatProbes();
                    double distance=MigrationConfig.searchRadius()*(.5+.5*(i%2));
                    double x=self.x()+Math.cos(angle)*distance,y=self.y()+Math.sin(angle)*distance;
                    if(!self.canTraverse(terrain,x,y))continue;
                    var biome=terrain.tileAt((int)x,(int)y).biome();
                    if(self.preyTypes().stream().noneMatch(t->SpeciesConfig.forType(t).habitat().contains(biome)))continue;
                    targetX=x;targetY=y;travelRemaining=MigrationConfig.travelSeconds();break;
                }
            }
            if(travelRemaining==0){missingFood=0;return null;}
        }
        double dx=targetX-self.x(),dy=targetY-self.y(),distance=Math.hypot(dx,dy);
        if(distance<=MigrationConfig.arrivalRadius()){missingFood=0;travelRemaining=0;return null;}
        return new Steering(dx/distance,dy/distance,self.config().wanderFactor());
    }
    public boolean migrating() { return travelRemaining>0; }
    @Override public SaveData.BehaviorData snapshot() {
        var target=new SaveData.BehaviorData("MIGRATE_TARGET",targetX,targetY,travelRemaining,false,null,List.of());
        return new SaveData.BehaviorData("MIGRATE",0,0,missingFood,false,null,List.of(target));
    }
    public static MigrateBehavior restore(SaveData.BehaviorData data) {
        if(data.remaining()<0||data.children().size()!=1)throw new IllegalArgumentException("Invalid migration memory");
        var target=data.children().getFirst();
        if(!target.type().equals("MIGRATE_TARGET")||!Double.isFinite(target.heading())||!Double.isFinite(target.turn())||!Double.isFinite(target.remaining())
            ||target.heading()<0||target.heading()>=4096||target.turn()<0||target.turn()>=4096||target.remaining()<0||target.remaining()>MigrationConfig.travelSeconds())throw new IllegalArgumentException("Invalid migration target");
        var behavior=new MigrateBehavior();behavior.missingFood=data.remaining();behavior.targetX=target.heading();behavior.targetY=target.turn();behavior.travelRemaining=target.remaining();return behavior;
    }
}
