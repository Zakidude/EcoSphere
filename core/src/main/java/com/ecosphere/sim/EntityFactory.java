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
    public long nextId() { return nextId; }
    public void restoreNextId(long value) {
        if(value<nextId)throw new IllegalArgumentException("Invalid next entity ID");nextId=value;
    }
    /** Reconstructs identity without consuming the simulation RNG; entity Mementos restore behaviors afterward. */
    public static LivingThing restoreIdentity(com.ecosphere.sim.SaveData.EntityData data) {
        return construct(data.species(),data.id(),data.x(),data.y());
    }
    private static LivingThing construct(SpeciesType type,long id,double x,double y) {
        return switch(type) {
            case DEER -> new Deer(id,x,y);case RABBIT -> new Rabbit(id,x,y);case WOLF -> new Wolf(id,x,y);
            case VULTURE -> new Vulture(id,x,y);case CAMEL -> new Camel(id,x,y);case GOAT -> new Goat(id,x,y);
            case POLAR_BEAR -> new PolarBear(id,x,y);case SHRUB -> new Shrub(id,x,y);
            case FOX -> new Fox(id,x,y);case GRASS -> new Grass(id,x,y);case TREE -> new Tree(id,x,y);
        };
    }
    public LivingThing create(SpeciesType type, double x, double y) {
        Objects.requireNonNull(type, "type");
        if (nextId == Long.MAX_VALUE) { throw new IllegalStateException("Entity IDs exhausted"); }
        LivingThing entity = construct(type,nextId,x,y);
        nextId++;
        entity.configureBehavior(new java.util.Random(random.nextLong()));
        return entity;
    }
}
