package com.ecosphere.sim;
import com.ecosphere.event.SimEvent;
import com.ecosphere.entity.DeathCause;
import com.ecosphere.species.SpeciesType;
import java.util.*;
import java.util.function.Consumer;
/** Demonstrates an Observer maintaining population counters and immutable simulation-time snapshots. */
public final class PopulationTracker implements Consumer<SimEvent> {
    /** Demonstrates encapsulation of an immutable history sample. */
    public record Sample(double time, Map<SpeciesType,Long> counts) {
        public Sample { counts = Map.copyOf(counts); }
    }
    private final double interval;
    private final EnumMap<SpeciesType,Long> counts = new EnumMap<>(SpeciesType.class);
    private final EnumMap<DeathCause,Long> deaths = new EnumMap<>(DeathCause.class);
    private final List<Sample> history = new ArrayList<>();
    private final List<SimEvent> disasterStarts = new ArrayList<>();
    private long births;
    private long meals;
    private double nextSample;
    public PopulationTracker(double interval) {
        if (!Double.isFinite(interval) || interval<=0) { throw new IllegalArgumentException("Invalid interval"); }
        this.interval=interval;
        for (var type: SpeciesType.values()) { counts.put(type,0L); }
        for (var cause: DeathCause.values()) { deaths.put(cause,0L); }
    }
    @Override public void accept(SimEvent event) {
        switch(event.type()) {
            case BORN -> { counts.merge(event.species(),1L,Long::sum); births++; }
            case DIED -> { counts.merge(event.species(),-1L,Long::sum); deaths.merge(event.cause(),1L,Long::sum); }
            case ATE -> meals++;
            case DISASTER_STARTED -> disasterStarts.add(event);
            case DISASTER_ENDED -> { }
        }
    }
    public void record(double time) {
        if (!Double.isFinite(time) || time<0) { throw new IllegalArgumentException("Invalid time"); }
        if (time+1e-9>=nextSample) {
            history.add(new Sample(time,counts)); nextSample=time+interval;
        }
    }
    public SaveData.PopulationData snapshot() { return new SaveData.PopulationData(interval,nextSample,counts,deaths,history,disasterStarts,births,meals); }
    public static PopulationTracker restore(SaveData.PopulationData data,double time) {
        PopulationTracker tracker=new PopulationTracker(data.interval());
        if(!Double.isFinite(data.nextSample())||data.nextSample()<0||data.nextSample()>time+data.interval()+1e-8||data.births()<0||data.meals()<0)throw new IllegalArgumentException("Invalid population counters");
        if(!data.counts().keySet().equals(tracker.counts.keySet())||!data.deaths().keySet().equals(tracker.deaths.keySet()))throw new IllegalArgumentException("Missing population counters");
        long living=0,dead=0;
        for(long count:data.counts().values()){if(count<0)throw new IllegalArgumentException("Negative population");living=Math.addExact(living,count);}
        for(long count:data.deaths().values()){if(count<0)throw new IllegalArgumentException("Negative deaths");dead=Math.addExact(dead,count);}
        if(Math.addExact(living,dead)!=data.births())throw new IllegalArgumentException("Inconsistent birth/death counters");
        double previous=-1;
        for(var sample:data.history()) {
            if(!Double.isFinite(sample.time())||sample.time()<0||sample.time()>time+1e-8||sample.time()<=previous||!sample.counts().keySet().equals(tracker.counts.keySet())||sample.counts().values().stream().anyMatch(v->v<0))throw new IllegalArgumentException("Invalid population history");
            previous=sample.time();
        }
        for(var event:data.disasterStarts())if(event.type()!=SimEvent.Type.DISASTER_STARTED||event.time()>time+1e-8)throw new IllegalArgumentException("Invalid disaster history");
        tracker.counts.putAll(data.counts());tracker.deaths.putAll(data.deaths());tracker.history.addAll(data.history());
        tracker.disasterStarts.addAll(data.disasterStarts());tracker.births=data.births();tracker.meals=data.meals();tracker.nextSample=data.nextSample();return tracker;
    }
    public Map<SpeciesType,Long> counts() { return Collections.unmodifiableMap(counts); }
    public Map<DeathCause,Long> deaths() { return Collections.unmodifiableMap(deaths); }
    public List<Sample> history() { return List.copyOf(history); }
    public List<SimEvent> disasterStarts() { return List.copyOf(disasterStarts); }
    public long births() { return births; }
    public long meals() { return meals; }
}
