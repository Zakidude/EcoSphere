package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
/** Demonstrates Strategy polymorphism for chasing without attacking or consuming prey. */
public final class HuntBehavior implements BehaviorStrategy {
    @Override public com.ecosphere.sim.SaveData.BehaviorData snapshot() { return com.ecosphere.sim.SaveData.BehaviorData.simple("HUNT"); }
    @Override public Steering decide(Animal self, Perception perception, double dt) {
        if (!self.isHungry() || (perception.prey().isEmpty() && (self.herd()==null || self.herd().target()==null))) { return null; }
        var prey = self.herd()!=null && self.herd().target()!=null?self.herd().target():perception.prey().getFirst();
        self.pursueFood(prey);
        double[] approach=self.herd()==null?new double[]{prey.x(),prey.y()}:self.herd().approach(self,prey);
        double dx = approach[0] - self.x(), dy = approach[1] - self.y();
        double distance = Math.hypot(dx, dy);
        double stop = (self.size() + prey.size()) / 2;
        if (distance <= stop) { return new Steering(0, 0, 0); }
        double factor = dt > 0 ? Math.min(self.config().huntFactor(), (distance - stop) / (self.speed() * dt)) : 0;
        return new Steering(dx / distance, dy / distance, factor);
    }
}
