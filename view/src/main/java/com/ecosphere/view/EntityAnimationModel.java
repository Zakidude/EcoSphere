package com.ecosphere.view;

import com.ecosphere.entity.*;
import com.ecosphere.event.*;
import com.ecosphere.sim.Simulation;
import com.ecosphere.species.SpeciesType;
import java.util.*;
import java.util.function.*;

/** Demonstrates view/core separation: Observer death snapshots and animation clocks never mutate simulation. */
public final class EntityAnimationModel implements AutoCloseable {
    /** Demonstrates immutable presentation data shared by the live and corpse drawing paths. */
    public record Frame(long id,SpeciesType species,double x,double y,double size,int color,AnimalState state,
                        boolean animal,boolean left,boolean hungry,boolean baby,boolean moving,float time,float opacity) { }
    /** Encapsulates persistent facing and animation time for one live entity. */
    private static final class Track {
        private AnimalState state;
        private float time;
        private boolean left;
    }
    /** Encapsulates a frozen death pose and its view-time lifetime. */
    private static final class Corpse {
        private final Frame frame;
        private float time;
        private Corpse(Frame frame) { this.frame=frame; }
    }
    private static final float FADE_SECONDS=2;
    private static final Map<SpeciesType,com.ecosphere.species.SpeciesConfig> CONFIGS;
    static {var configs=new EnumMap<SpeciesType,com.ecosphere.species.SpeciesConfig>(SpeciesType.class);for(var type:SpeciesType.values())configs.put(type,com.ecosphere.species.SpeciesConfig.forType(type));CONFIGS=Map.copyOf(configs);}
    private java.util.List<com.ecosphere.sim.SaveData.EntityData> published;
    public void acceptSnapshot(java.util.List<com.ecosphere.sim.SaveData.EntityData> entities) { published=java.util.List.copyOf(entities); }
    private final Simulation simulation;
    private final ToDoubleFunction<SpeciesType> deathDuration;
    private final Map<Long,Track> tracks=new HashMap<>();
    private final List<Corpse> corpses=new ArrayList<>();
    private final Consumer<SimEvent> listener=this::onEvent;
    public EntityAnimationModel(Simulation simulation,ToDoubleFunction<SpeciesType> deathDuration) {
        this.simulation=Objects.requireNonNull(simulation); this.deathDuration=Objects.requireNonNull(deathDuration);
        simulation.events().subscribe(listener);
    }
    private void onEvent(SimEvent event) {
        if(event.type()!=SimEvent.Type.DIED) { return; }
        // DIED is delivered before removal, including deaths of babies born between render frames.
        for(LivingThing entity:simulation.entities()) {
            if(entity.id()==event.entityId()) {
                Track previous=tracks.remove(entity.id());
                boolean left=previous!=null ? previous.left : entity.x()<entity.interpolatedX(0);
                Frame frame=snapshot(entity,1,AnimalState.DEAD,left,0,1);
                corpses.add(new Corpse(frame)); return;
            }
        }
    }
    public List<Frame> frames(double alpha,float animationDelta,float realDelta) {
        if(!Float.isFinite(animationDelta) || animationDelta<0 || !Float.isFinite(realDelta) || realDelta<0) {
            throw new IllegalArgumentException("Invalid presentation time");
        }
        List<Frame> frames=new ArrayList<>(); Set<Long> active=new HashSet<>();
        if(published!=null)for(var entity:published) {
            if(!entity.alive())continue;
            active.add(entity.id());
            AnimalState state=entity.animal()==null?AnimalState.RESTING:entity.animal().state();
            Track track=tracks.computeIfAbsent(entity.id(),id->new Track());
            if(track.state!=state){track.state=state;track.time=0;}else track.time+=animationDelta;
            if(Math.abs(entity.x()-entity.previousX())>1e-8)track.left=entity.x()<entity.previousX();
            frames.add(snapshot(entity,alpha,state,track.left,track.time));
        }
        else for(LivingThing entity:simulation.entities()) {
            if(!entity.isAlive()) { continue; }
            active.add(entity.id());
            AnimalState state=entity instanceof Animal animal ? animal.getState() : AnimalState.RESTING;
            Track track=tracks.computeIfAbsent(entity.id(),id->new Track());
            if(track.state!=state) { track.state=state; track.time=0; } else { track.time+=animationDelta; }
            double dx=entity.x()-entity.interpolatedX(0);
            if(Math.abs(dx)>1e-8) { track.left=dx<0; }
            frames.add(snapshot(entity,alpha,state,track.left,track.time,1));
        }
        tracks.keySet().removeIf(id->!active.contains(id));
        for(var iterator=corpses.iterator();iterator.hasNext();) {
            Corpse corpse=iterator.next(); corpse.time+=realDelta;
            float duration=(float)deathDuration.applyAsDouble(corpse.frame.species());
            float opacity=1-Math.clamp((corpse.time-duration)/FADE_SECONDS,0,1);
            if(opacity<=0) { iterator.remove(); continue; }
            Frame f=corpse.frame;
            frames.add(new Frame(f.id(),f.species(),f.x(),f.y(),f.size(),f.color(),AnimalState.DEAD,
                    f.animal(),f.left(),false,f.baby(),false,corpse.time,opacity));
        }
        return frames;
    }
    private static Frame snapshot(com.ecosphere.sim.SaveData.EntityData e,double alpha,AnimalState state,boolean left,float time) {
        var config=CONFIGS.get(e.species());
        boolean baby=e.baby()&&e.age()<config.maturityAge();double scale=baby?config.babyScale()+(1-config.babyScale())*e.age()/config.maturityAge():1;
        return new Frame(e.id(),e.species(),e.previousX()+(e.x()-e.previousX())*alpha,e.previousY()+(e.y()-e.previousY())*alpha,
            config.size()*scale,config.color(),state,e.animal()!=null,left,e.animal()!=null&&e.energy()<config.maxEnergy()*scale*config.hungerThreshold(),baby,
            Math.hypot(e.x()-e.previousX(),e.y()-e.previousY())>1e-8,time,1);
    }
    private static Frame snapshot(LivingThing entity,double alpha,AnimalState state,boolean left,float time,float opacity) {
        boolean animal=entity instanceof Animal;
        boolean hungry=entity instanceof Animal value && value.isHungry();
        boolean moving=Math.hypot(entity.x()-entity.interpolatedX(0),entity.y()-entity.interpolatedY(0))>1e-8;
        return new Frame(entity.id(),entity.species(),entity.interpolatedX(alpha),entity.interpolatedY(alpha),
                entity.size(),entity.color(),state,animal,left,hungry,entity.isBaby(),moving,time,opacity);
    }
    public int corpseCount() { return corpses.size(); }
    @Override public void close() { simulation.events().unsubscribe(listener); corpses.clear(); tracks.clear(); }
}
