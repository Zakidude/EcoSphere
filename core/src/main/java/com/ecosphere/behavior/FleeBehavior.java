package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
/** Demonstrates Strategy polymorphism for fleeing the nearest threatening predator. */
public final class FleeBehavior implements BehaviorStrategy {
    @Override public Steering decide(Animal self, Perception perception, double dt) {
        if (perception.predators().isEmpty()) { return null; }
        var threat = perception.predators().getFirst();
        double dx = self.x() - threat.x(), dy = self.y() - threat.y();
        double distance = Math.hypot(dx, dy);
        if (distance == 0) { return new Steering(self.id() < threat.id() ? -1 : 1, 0, 1.5); }
        return new Steering(dx / distance, dy / distance, 1.5);
    }
}
