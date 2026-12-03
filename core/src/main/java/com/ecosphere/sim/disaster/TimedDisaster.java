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
    protected final double duration() { return duration; }
    protected final double elapsed() { return elapsed; }
    @Override public final com.ecosphere.sim.SaveData.DisasterData snapshot() {
        if(!started||finished)throw new IllegalStateException("Only active disasters belong in a save");
        return new com.ecosphere.sim.SaveData.DisasterData(kind(),duration,elapsed,x(),y());
    }
    /** Rebuilds a Command without start(), damage, RNG draws or duplicate Observer notifications. */
    public static TimedDisaster restore(Simulation simulation,com.ecosphere.sim.SaveData.DisasterData data) {
        if(!Double.isFinite(data.duration())||!Double.isFinite(data.elapsed())||data.duration()<=0
                ||data.elapsed()<0||data.elapsed()+1e-9>=data.duration())throw new IllegalArgumentException("Invalid active disaster timer");
        Wildfire.validatePosition(data.x(),data.y());
        TimedDisaster result=switch(data.kind()) {
            case DROUGHT -> new Drought(simulation,data.duration());
            case BLIZZARD -> new Blizzard(simulation,data.duration());
            case WILDFIRE -> new Wildfire(simulation,data.x(),data.y(),data.duration());
            case PLAGUE, METEOR -> throw new IllegalArgumentException("Instant disaster cannot be active in a save");
        };
        result.elapsed=data.elapsed();result.started=true;return result;
    }
    @Override public final boolean isFinished() { return finished; }
}
