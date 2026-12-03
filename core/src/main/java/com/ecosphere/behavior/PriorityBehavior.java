package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
import java.util.List;
/** Demonstrates the Composite pattern over ordered Strategy implementations. */
public final class PriorityBehavior implements BehaviorStrategy {
    private final List<BehaviorStrategy> behaviors;
    public PriorityBehavior(List<BehaviorStrategy> behaviors) { this.behaviors = List.copyOf(behaviors); }
    @Override public Steering decide(Animal self, Perception perception, double dt) {
        for (BehaviorStrategy behavior : behaviors) {
            Steering result = behavior.decide(self, perception, dt);
            if (result != null) { return result; }
        }
        return null;
    }
}
