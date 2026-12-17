package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
import com.ecosphere.entity.LivingThing;
import com.ecosphere.world.SpatialGrid;
import java.util.*;
/** Demonstrates encapsulation of local perception through read-only views and reusable owner-thread buffers built through spatial queries. */
public final class Perception {
    private SpatialGrid grid;
    private final List<LivingThing> threats=new ArrayList<>(),food=new ArrayList<>(),peers=new ArrayList<>(),candidates=new ArrayList<>();
    private final List<LivingThing> predators=Collections.unmodifiableList(threats),prey=Collections.unmodifiableList(food),sameSpecies=Collections.unmodifiableList(peers);
    private final Comparator<LivingThing> nearest;
    public Perception(Animal self,SpatialGrid grid) {
        nearest=Comparator.comparingDouble((LivingThing other)->(other.x()-self.x())*(other.x()-self.x())+(other.y()-self.y())*(other.y()-self.y())).thenComparingLong(LivingThing::id);
        refresh(self,grid);
    }
    /** Only the simulation owner refreshes these buffers, before any animal moves. */
    public void refresh(Animal self,SpatialGrid grid) {
        this.grid=grid;threats.clear();food.clear();peers.clear();
        grid.queryRadiusInto(self.x(),self.y(),self.visionRadius(),candidates);
        for(var other:candidates) {
            if(other==self)continue;
            if(other.preyTypes().contains(self.species()))threats.add(other);
            if(self.preyTypes().contains(other.species())&&!self.ignoresTarget(other.id()))food.add(other);
            if(self.species()==other.species())peers.add(other);
        }
        threats.sort(nearest);food.sort(nearest);peers.sort(nearest);
    }
    public List<LivingThing> predators() { return predators; }
    public List<LivingThing> prey() { return prey; }
    public List<LivingThing> sameSpecies() { return sameSpecies; }
    /** A lazily queried far-food destination; local vision lists remain unchanged. */
    public Optional<LivingThing> migrationFood(Animal self,double radius) {
        return grid.queryRadiusUnordered(self.x(),self.y(),radius).stream()
            .filter(e->e!=self && self.preyTypes().contains(e.species()) && !self.ignoresTarget(e.id())
                && self.canTraverse(self.navigationTerrain(),e.x(),e.y()))
            .min(Comparator.comparingDouble((LivingThing e)->Math.hypot(e.x()-self.x(),e.y()-self.y())).thenComparingLong(LivingThing::id));
    }
}
