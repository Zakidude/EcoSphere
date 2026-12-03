package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
import com.ecosphere.entity.LivingThing;
import com.ecosphere.world.SpatialGrid;
import java.util.*;
/** Demonstrates encapsulation of local, immutable perception lists built through spatial queries. */
public final class Perception {
    private final List<LivingThing> predators;
    private final List<LivingThing> prey;
    private final List<LivingThing> sameSpecies;
    public Perception(Animal self, SpatialGrid grid) {
        var threats = new ArrayList<LivingThing>();
        var food = new ArrayList<LivingThing>();
        var peers = new ArrayList<LivingThing>();
        for (LivingThing other : grid.queryRadiusUnordered(self.x(), self.y(), self.visionRadius())) {
            if (other == self) { continue; }
            if (other.preyTypes().contains(self.species())) { threats.add(other); }
            if (self.preyTypes().contains(other.species()) && !self.ignoresTarget(other.id())) { food.add(other); }
            if (self.species() == other.species()) { peers.add(other); }
        }
        Comparator<LivingThing> nearest = Comparator.comparingDouble((LivingThing other) ->
                Math.hypot(other.x() - self.x(), other.y() - self.y())).thenComparingLong(LivingThing::id);
        threats.sort(nearest); food.sort(nearest); peers.sort(nearest);
        predators = List.copyOf(threats); prey = List.copyOf(food); sameSpecies = List.copyOf(peers);
    }
    public List<LivingThing> predators() { return predators; }
    public List<LivingThing> prey() { return prey; }
    public List<LivingThing> sameSpecies() { return sameSpecies; }
}
