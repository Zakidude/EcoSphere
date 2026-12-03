package com.ecosphere.entity;
import com.ecosphere.species.SpeciesType;
import com.ecosphere.world.Biome;
import java.util.Set;
/** Demonstrates specialization through inheritance with an encapsulated diet contract. */
public abstract class Predator extends Animal {
    protected Predator(long id, double x, double y, double speed, double maxAge, double maxEnergy,
                         double drain, double size, int color, SpeciesType type, Set<Biome> habitat) {
        super(id, x, y, speed, maxAge, maxEnergy, drain, size, color, type, habitat);
    }
    @Override
    public final DietType diet() { return DietType.ANIMALS; }
    @Override
    protected final com.ecosphere.behavior.BehaviorStrategy defaultBehavior(java.util.Random random) {
        return new com.ecosphere.behavior.PriorityBehavior(java.util.List.of(
                new com.ecosphere.behavior.HuntBehavior(), new com.ecosphere.behavior.WanderBehavior(random)));
    }
}
