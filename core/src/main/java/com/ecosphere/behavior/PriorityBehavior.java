package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
import java.util.List;
/** Demonstrates the Composite pattern over ordered Strategy implementations. */
public final class PriorityBehavior implements BehaviorStrategy {
    private final List<BehaviorStrategy> behaviors;
    public PriorityBehavior(List<BehaviorStrategy> behaviors) { this.behaviors = List.copyOf(behaviors); }
    @Override public com.ecosphere.sim.SaveData.BehaviorData snapshot() {
        return new com.ecosphere.sim.SaveData.BehaviorData("PRIORITY",0,0,0,false,null,behaviors.stream().map(BehaviorStrategy::snapshot).toList());
    }
    @Override public void observe(Animal self,Perception perception,double dt) {
        for(int index=0;index<behaviors.size();index++)behaviors.get(index).observe(self,perception,dt);
    }
    @Override public Steering decide(Animal self, Perception perception, double dt) {
        for (int index=0;index<behaviors.size();index++) {
            Steering result = behaviors.get(index).decide(self, perception, dt);
            if (result != null) { return result; }
        }
        return null;
    }
}
