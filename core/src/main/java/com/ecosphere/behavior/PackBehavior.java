package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
import com.ecosphere.sim.SaveData;
/** Demonstrates composition: pack cohesion reuses social steering after urgent needs and feeding. */
public final class PackBehavior implements BehaviorStrategy {
    private final HerdBehavior cohesion=new HerdBehavior();
    @Override public Steering decide(Animal self,Perception perception,double dt) { return cohesion.decide(self,perception,dt); }
    @Override public SaveData.BehaviorData snapshot() { return SaveData.BehaviorData.simple("PACK"); }
}
