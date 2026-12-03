package com.ecosphere.sim.disaster;
import com.ecosphere.sim.*;
import com.ecosphere.entity.DeathCause;
/** Demonstrates an instant area-kill Command using spatial queries. */
public final class Meteor extends TimedDisaster {
    @Override public Disaster copyFor(Simulation receiver) { return new Meteor(receiver,x,y,radius); }
    @Override public Kind kind() { return Kind.METEOR; }
    private final double x;
    private final double y;
    private final double radius;
    public Meteor(Simulation sim,double x,double y) { this(sim,x,y,WeatherEffects.meteorRadius()); }
    public Meteor(Simulation sim,double x,double y,double radius) {
        super(sim,0);Wildfire.validatePosition(x,y);
        if(!Double.isFinite(radius)||radius<=0)throw new IllegalArgumentException("Invalid meteor radius");
        this.x=x;this.y=y;this.radius=radius;
    }
    @Override public String name() { return "Meteor"; }
    @Override public double x() { return x; }
    @Override public double y() { return y; }
    @Override public double radius() { return radius; }
    @Override protected void onStart() {
        for(var entity:simulation().spatialGrid().queryRadius(x,y,radius))entity.die(DeathCause.METEOR);
    }
}
