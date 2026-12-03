package com.ecosphere.sim.disaster;

import com.ecosphere.sim.Simulation;
import com.ecosphere.event.SimEvent;
import java.util.Objects;

/** Demonstrates a Template Method that guarantees exactly one start and end notification per Command. */
public abstract class TimedDisaster implements Disaster {
    private final Simulation simulation;
    private final double duration;
    private double elapsed;
    private boolean started;
    private boolean finished;
    protected TimedDisaster(Simulation simulation,double duration) {
        this.simulation=Objects.requireNonNull(simulation);
        if(!Double.isFinite(duration)||duration<0)throw new IllegalArgumentException("Invalid duration");
        this.duration=duration;
    }
    @Override public final Simulation simulation() { return simulation; }
    @Override public final void start() {
        if(started)throw new IllegalStateException("Disaster already started");
        started=true;publish(SimEvent.Type.DISASTER_STARTED);onStart();
        if(duration==0)finish();
    }
    @Override public final void update(double dt) {
        if(!Double.isFinite(dt)||dt<0)throw new IllegalArgumentException("Invalid disaster timestep");
        if(!started)throw new IllegalStateException("Start disaster first");
        if(finished)return;
        double step=Math.min(dt,duration-elapsed);elapsed+=step;onUpdate(step);
        if(elapsed+1e-9>=duration)finish();
    }
    private void finish() { if(!finished){finished=true;publish(SimEvent.Type.DISASTER_ENDED);} }
    private void publish(SimEvent.Type type) { simulation.events().publish(SimEvent.disaster(type,simulation.eventTime(),name())); }
    protected void onStart() { }
    protected void onUpdate(double dt) { }
    protected final double elapsed() { return elapsed; }
    @Override public final boolean isFinished() { return finished; }
}
