package com.ecosphere.sim.disaster;
import com.ecosphere.sim.*;
import com.ecosphere.entity.*;
/** Demonstrates an expanding spatial Command and polymorphic hazard steering without changing animal strategies. */
public final class Wildfire extends TimedDisaster {
    @Override public Disaster copyFor(Simulation receiver) { return new Wildfire(receiver,x,y,duration()); }
    @Override public Kind kind() { return Kind.WILDFIRE; }
    private final double x;
    private final double y;
    public Wildfire(Simulation sim,double x,double y) { this(sim,x,y,WeatherEffects.fireDuration()); }
    public Wildfire(Simulation sim,double x,double y,double duration) {
        super(sim,duration);validatePosition(x,y);this.x=x;this.y=y;
    }
    static void validatePosition(double x,double y) {
        if(!Double.isFinite(x)||!Double.isFinite(y)||x<0||y<0||x>=4096||y>=4096)throw new IllegalArgumentException("Outside world");
    }
    @Override public String name() { return "Wildfire"; }
    @Override public double x() { return x; }
    @Override public double y() { return y; }
    @Override public double radius() { return WeatherEffects.fireInitialRadius()+elapsed()*WeatherEffects.fireSpread(); }
    @Override protected void onStart() { burn(); }
    @Override protected void onUpdate(double dt) { burn(); }
    private void burn() {
        for(var entity:simulation().spatialGrid().queryRadius(x,y,radius()))entity.exposeToFire();
    }
    @Override public void steer(LivingThing animal) {
        if(Math.hypot(animal.x()-x,animal.y()-y)<=radius()+WeatherEffects.fireFleeMargin())animal.fleeFrom(x,y);
    }
}
