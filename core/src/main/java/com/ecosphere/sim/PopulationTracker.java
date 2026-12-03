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
    public Map<SpeciesType,Long> counts() { return Collections.unmodifiableMap(counts); }
    public Map<DeathCause,Long> deaths() { return Collections.unmodifiableMap(deaths); }
    public List<Sample> history() { return List.copyOf(history); }
    public List<SimEvent> disasterStarts() { return List.copyOf(disasterStarts); }
    public long births() { return births; }
    public long meals() { return meals; }
}
