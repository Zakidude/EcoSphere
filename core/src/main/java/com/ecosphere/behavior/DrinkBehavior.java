package com.ecosphere.behavior;
import com.ecosphere.entity.*;
import com.ecosphere.sim.SaveData;
/** Demonstrates a stateless Strategy; urgent and normal slots share Animal's saved water waypoint. */
public final class DrinkBehavior implements BehaviorStrategy {
    private final boolean urgent;
    public DrinkBehavior(boolean urgent) { this.urgent=urgent; }
    @Override public Steering decide(Animal self,Perception perception,double dt) {
        if(self.thirst()<(urgent?self.needs().urgent():self.needs().thirsty()) && !(self.wasDrinking() && self.thirst()>0 && !urgent))return null;
        var target=self.waterDestination();if(target.isEmpty())return null;
        double dx=target.get().x()-self.x(),dy=target.get().y()-self.y(),distance=Math.hypot(dx,dy);
        if(self.atWaterDestination()){self.transitionTo(AnimalState.DRINKING);return new Steering(0,0,0);}
        double factor=dt>0?Math.min(self.config().huntFactor(),(distance-self.needs().drinkRange())/(self.speed()*dt)):0;
        return new Steering(dx/distance,dy/distance,Math.max(0,factor));
    }
    @Override public SaveData.BehaviorData snapshot() { return SaveData.BehaviorData.simple(urgent?"URGENT_DRINK":"DRINK"); }
}
