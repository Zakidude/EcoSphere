package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
import com.ecosphere.sim.SaveData;
/** Demonstrates Strategy selection of nearby carrion after live-food hunting. */
public final class ScavengeBehavior implements BehaviorStrategy {
    @Override public Steering decide(Animal self,Perception perception,double dt) {
        if(!self.isHungry()||!self.scavenges()||self.carcasses()==null)return null;
        var found=self.carcasses().nearest(self.x(),self.y(),self.visionRadius());if(found.isEmpty())return null;
        var c=found.get();self.pursueCarcass(c);double dx=c.x()-self.x(),dy=c.y()-self.y(),d=Math.hypot(dx,dy),stop=(self.size()+c.size())/2;
        if(d<=stop)return new Steering(0,0,0);return new Steering(dx/d,dy/d,dt>0?Math.min(self.config().huntFactor(),(d-stop)/(self.speed()*dt)):0);
    }
    @Override public SaveData.BehaviorData snapshot(){return SaveData.BehaviorData.simple("SCAVENGE");}
}
