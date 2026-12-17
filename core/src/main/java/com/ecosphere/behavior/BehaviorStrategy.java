package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
/** Demonstrates the Strategy abstraction. Null means not applicable; a zero steering result means stop. */
@FunctionalInterface
public interface BehaviorStrategy {
    Steering decide(Animal self, Perception perception, double dt);
    default void observe(Animal self,Perception perception,double dt) { }
    default com.ecosphere.sim.SaveData.BehaviorData snapshot() {
        throw new IllegalStateException("This custom behavior does not support saving");
    }
    static BehaviorStrategy restore(com.ecosphere.sim.SaveData.BehaviorData data) {
        java.util.Objects.requireNonNull(data);
        if(!Double.isFinite(data.heading())||!Double.isFinite(data.turn())||!Double.isFinite(data.remaining()))throw new IllegalArgumentException("Invalid behavior state");
        return switch(data.type()) {
            case "SCAVENGE" -> new ScavengeBehavior();
            case "DRINK" -> new DrinkBehavior(false);case "URGENT_DRINK" -> new DrinkBehavior(true);
            case "SLEEP" -> new SleepBehavior();case "HERD" -> new HerdBehavior();case "PACK" -> new PackBehavior();
            case "FLEE" -> new FleeBehavior();
            case "HUNT" -> new HuntBehavior();
            case "SEEK_FOOD" -> new SeekFoodBehavior();
            case "MIGRATE" -> MigrateBehavior.restore(data);
            case "WANDER" -> WanderBehavior.restore(data);
            case "PRIORITY" -> new PriorityBehavior(data.children().stream().map(BehaviorStrategy::restore).toList());
            default -> throw new IllegalArgumentException("Unknown behavior: "+data.type());
        };
    }
}
