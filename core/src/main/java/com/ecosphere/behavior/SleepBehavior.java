package com.ecosphere.behavior;
import com.ecosphere.entity.*;
import com.ecosphere.sim.*;
/** Demonstrates State/Strategy cooperation: rest only at a safe point during the configured inactive half-day. */
public final class SleepBehavior implements BehaviorStrategy {
    @Override public Steering decide(Animal self,Perception perception,double dt) {
        boolean day=WorldClock.getInstance().dayFraction()<self.needs().restStart();
        if(day!=self.needs().nocturnal() || !perception.predators().isEmpty() || (self.herd()!=null && self.herd().threat()!=null))return null;
        self.transitionTo(AnimalState.SLEEPING);return new Steering(0,0,0);
    }
    @Override public SaveData.BehaviorData snapshot() { return SaveData.BehaviorData.simple("SLEEP"); }
}
