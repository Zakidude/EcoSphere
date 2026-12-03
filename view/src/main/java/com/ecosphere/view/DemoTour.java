package com.ecosphere.view;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import java.util.List;

/** Demonstrates encapsulation of a presentation-only camera itinerary, independent of simulation time. */
public final class DemoTour extends InputAdapter {
    /** Demonstrates an immutable camera waypoint. */
    public record Point(float x,float y) { }
    private static final double LEG_SECONDS=14;
    private final List<Point> route=List.of(new Point(2048,1984),new Point(2048,1792),
            new Point(2208,1920),new Point(2144,2080));
    private boolean active;
    private double elapsed;
    public Point start() { return route.getFirst(); }
    public boolean active() { return active; }
    public void stop() { active=false;elapsed=0; }
    @Override public boolean keyDown(int key) {
        if(key!=Input.Keys.C)return false;
        active=!active;if(active)elapsed=0;return true;
    }
    public Point update(float delta) {
        if(!Float.isFinite(delta)||delta<0)throw new IllegalArgumentException("Invalid tour time");
        if(active)elapsed+=delta;
        double leg=elapsed/LEG_SECONDS;int index=(int)(Math.floor(leg)%route.size());
        float t=(float)(leg-Math.floor(leg));t=t*t*(3-2*t);
        Point a=route.get(index),b=route.get((index+1)%route.size());
        return new Point(a.x()+(b.x()-a.x())*t,a.y()+(b.y()-a.y())*t);
    }
}
