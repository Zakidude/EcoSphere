package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
/** Demonstrates Strategy polymorphism for fleeing the nearest threatening predator. */
public final class FleeBehavior implements BehaviorStrategy {
    @Override public com.ecosphere.sim.SaveData.BehaviorData snapshot() { return com.ecosphere.sim.SaveData.BehaviorData.simple("FLEE"); }
    @Override public Steering decide(Animal self, Perception perception, double dt) {
        var shared=self.herd()==null?null:self.herd().threat();
        if (perception.predators().isEmpty() && shared==null) { return null; }
        self.transitionTo(com.ecosphere.entity.AnimalState.FLEEING);
        var threat = perception.predators().isEmpty()?shared:perception.predators().getFirst();
        double dx = self.x() - threat.x(), dy = self.y() - threat.y();
        double distance = Math.hypot(dx, dy);
        if (distance == 0) { return new Steering(self.id() < threat.id() ? -1 : 1, 0, self.config().fleeFactor()); }
        return new Steering(dx / distance, dy / distance, self.config().fleeFactor());
    }
}
