package com.ecosphere.ui;
import com.ecosphere.event.SimEvent;
import com.ecosphere.sim.*;
import java.util.*;
import java.util.function.Consumer;
/** Demonstrates an Observer adapting immutable history into a bounded live chart window. */
public final class PopulationGraphModel implements AutoCloseable {
    /** Demonstrates an immutable chart-data projection. */
    public record Data(List<PopulationTracker.Sample> samples,double start,double end,double maximum,List<SimEvent> disasters) {
        public double maximumFor(java.util.Set<com.ecosphere.species.SpeciesType> types) {
            long max=0;for(var sample:samples)for(var type:types)max=Math.max(max,sample.counts().get(type));return Math.max(1,Math.ceil(max*1.1));
        }
        public Data { samples=List.copyOf(samples);disasters=List.copyOf(disasters); }
    }
    private final Simulation simulation;
    private final Consumer<SimEvent> listener=event->dirty=true;
    private boolean dirty=true;
    private double lastTime=-1;
    private Data cached;
    public PopulationGraphModel(Simulation simulation) { this.simulation=simulation;simulation.events().subscribe(listener); }
    public Data data() {
        double now=simulation.time();
        if(!dirty && lastTime==now && cached!=null)return cached;
        double start=Math.max(0,now-600),end=Math.max(60,now),maximum=1;
        var samples=new ArrayList<PopulationTracker.Sample>();
        PopulationTracker.Sample previous=null;
        for(var sample:simulation.populationTracker().history()) {
            if(sample.time()<start) { previous=sample;continue; }
            if(previous!=null) { samples.add(previous);previous=null; }
            samples.add(sample);
        }
        if(samples.isEmpty() && previous!=null)samples.add(previous);
        var current=new PopulationTracker.Sample(now,simulation.counts());
        if(!samples.isEmpty() && samples.getLast().time()==now)samples.set(samples.size()-1,current);else samples.add(current);
        for(var sample:samples)for(long count:sample.counts().values())maximum=Math.max(maximum,count);
        cached=new Data(samples,start,end,Math.ceil(maximum*1.1/10)*10,simulation.populationTracker().disasterStarts().stream().filter(e->e.time()>=start && e.time()<=end).toList());lastTime=now;dirty=false;return cached;
    }
    @Override public void close() { simulation.events().unsubscribe(listener); }
}
