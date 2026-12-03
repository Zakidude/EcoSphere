package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
import java.util.Objects;
import java.util.Random;
/** Demonstrates a stateful Strategy with an injected Random and smoothly evolving heading. One instance per animal. */
public final class WanderBehavior implements BehaviorStrategy {
    private final Random random;
    private double heading;
    private double turn;
    private double remaining;
    private boolean paused;
    public WanderBehavior(Random random) {
        this.random = Objects.requireNonNull(random);
        heading = random.nextDouble() * Math.PI * 2;
    }
    private WanderBehavior(com.ecosphere.sim.SaveData.BehaviorData data) {
        random=com.ecosphere.sim.RandomState.restore(data.randomState());heading=data.heading();turn=data.turn();remaining=data.remaining();paused=data.paused();
    }
    public static WanderBehavior restore(com.ecosphere.sim.SaveData.BehaviorData data) { return new WanderBehavior(data); }
    @Override public com.ecosphere.sim.SaveData.BehaviorData snapshot() {
        return new com.ecosphere.sim.SaveData.BehaviorData("WANDER",heading,turn,remaining,paused,com.ecosphere.sim.RandomState.capture(random),java.util.List.of());
    }
    @Override public Steering decide(Animal self, Perception perception, double dt) {
        if (!Double.isFinite(dt) || dt < 0) { throw new IllegalArgumentException("Invalid time"); }
        remaining -= dt;
        if (remaining <= 0) {
            remaining = self.config().wanderMinInterval() + random.nextDouble() * self.config().wanderIntervalRange();
            paused = random.nextDouble() < self.config().pauseChance();
            turn = (random.nextDouble() * 2 - 1) * self.config().turnRate();
        }
        heading += turn * dt;
        self.transitionTo(paused ? com.ecosphere.entity.AnimalState.RESTING : com.ecosphere.entity.AnimalState.WANDERING);
        return paused ? new Steering(0, 0, 0) : new Steering(Math.cos(heading), Math.sin(heading), self.config().wanderFactor());
    }
}
