package com.ecosphere.sim;

import com.ecosphere.entity.LivingThing;
import com.ecosphere.species.*;
import java.util.Objects;

/** Demonstrates the Factory pattern with monotonic IDs scoped to one simulation world. */
public final class EntityFactory {
    private long nextId = 1;
    private final java.util.Random random;
    public EntityFactory() { this(new java.util.Random(0)); }
    public EntityFactory(java.util.Random random) { this.random = Objects.requireNonNull(random); }

    public void reserveIdsThrough(long id) {
        if (id==Long.MAX_VALUE) { throw new IllegalArgumentException("ID exhausted"); }
        nextId=Math.max(nextId,id+1);
    }
    public LivingThing create(SpeciesType type, double x, double y) {
        Objects.requireNonNull(type, "type");
        if (nextId == Long.MAX_VALUE) { throw new IllegalStateException("Entity IDs exhausted"); }
        LivingThing entity = switch (type) {
            case DEER -> new Deer(nextId, x, y);
            case RABBIT -> new Rabbit(nextId, x, y);
            case WOLF -> new Wolf(nextId, x, y);
            case FOX -> new Fox(nextId, x, y);
            case GRASS -> new Grass(nextId, x, y);
            case TREE -> new Tree(nextId, x, y);
        };
        nextId++;
        entity.configureBehavior(new java.util.Random(random.nextLong()));
        return entity;
    }
}
