package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
/** Demonstrates the Strategy abstraction. Null means not applicable; a zero steering result means stop. */
@FunctionalInterface
public interface BehaviorStrategy {
    Steering decide(Animal self, Perception perception, double dt);
}
