package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
/** Demonstrates Strategy polymorphism for seeking the nearest edible plant when hungry. */
public final class SeekFoodBehavior implements BehaviorStrategy {
    @Override public com.ecosphere.sim.SaveData.BehaviorData snapshot() { return com.ecosphere.sim.SaveData.BehaviorData.simple("SEEK_FOOD"); }
    @Override public Steering decide(Animal self, Perception perception, double dt) {
        if (!self.isHungry() || perception.prey().isEmpty()) { return null; }
        var prey = perception.prey().getFirst();
        self.pursueFood(prey);
        double dx = prey.x() - self.x(), dy = prey.y() - self.y();
        double distance = Math.hypot(dx, dy);
        double stop = (self.size() + prey.size()) / 2;
        if (distance <= stop) { return new Steering(0, 0, 0); }
        double factor = dt > 0 ? Math.min(self.config().huntFactor(), (distance - stop) / (self.speed() * dt)) : 0;
        return new Steering(dx / distance, dy / distance, factor);
    }
}
