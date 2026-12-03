package com.ecosphere.view;

import com.ecosphere.sim.*;
import com.ecosphere.sim.disaster.Disaster;
import java.util.*;

/** Demonstrates read-only simulation projection and encapsulated, smoothly fading regional presentation state. */
public final class WeatherVisualModel {
    /** Demonstrates an immutable snapshot for a fading, view-only fire emitter. */
    public record Fire(double x,double y,double radius,float strength) { }
    /** Demonstrates private view-time memory retained after a core fire Command ends. */
    private static final class FireTrack {
        private double radius;
        private float strength;
    }
    private final Simulation simulation;
    private final VisualSettings settings;
    private final float[][] weights;
    private final Map<Disaster,FireTrack> fires=new LinkedHashMap<>();
    private List<Fire> visibleFires=List.of();
    private double time;
    public WeatherVisualModel(Simulation simulation,VisualSettings settings) {
        this.simulation=Objects.requireNonNull(simulation);this.settings=Objects.requireNonNull(settings);
        weights=new float[settings.weatherColumns()*settings.weatherRows()][WeatherType.values().length];
    }
    public void update(double x,double y,double width,double height,float dt) {
        if(!Float.isFinite(dt)||dt<0||width<=0||height<=0)throw new IllegalArgumentException("Invalid weather view");
        time+=dt;float blend=(float)-Math.expm1(-settings.weatherFadeRate()*dt);
        for(int row=0;row<settings.weatherRows();row++)for(int col=0;col<settings.weatherColumns();col++) {
            double wx=Math.clamp(x-width/2+width*(col+.5)/settings.weatherColumns(),0,Math.nextDown(4096.0));
            double wy=Math.clamp(y-height/2+height*(row+.5)/settings.weatherRows(),0,Math.nextDown(4096.0));
            var weather=simulation.weatherAt(wx,wy);float[] cell=weights[row*settings.weatherColumns()+col];
            for(var type:WeatherType.values())cell[type.ordinal()]+=((type==weather ? 1 : 0)-cell[type.ordinal()])*blend;
        }
        var active=simulation.activeDisasters();
        for(var disaster:active)if(disaster.kind()==Disaster.Kind.WILDFIRE) {
            var track=fires.computeIfAbsent(disaster,key->new FireTrack());track.radius=disaster.radius();
        }
        var visible=new ArrayList<Fire>();
        var iterator=fires.entrySet().iterator();
        while(iterator.hasNext()) {
            var entry=iterator.next();var source=entry.getKey();var track=entry.getValue();
            track.strength+=((source.isFinished() ? 0 : 1)-track.strength)*blend;
            if(source.isFinished() && track.strength<.001f){iterator.remove();continue;}
            if(visible.size()<settings.maxVisualFires() && Math.abs(source.x()-x)<width/2+track.radius
                    && Math.abs(source.y()-y)<height/2+track.radius)visible.add(new Fire(source.x(),source.y(),track.radius,track.strength));
        }
        visibleFires=List.copyOf(visible);
    }
    public float weight(int col,int row,WeatherType type) { return weights[row*settings.weatherColumns()+col][type.ordinal()]; }
    public float weightAt(float normalizedX,float normalizedY,WeatherType type) {
        float x=normalizedX*settings.weatherColumns()-.5f,y=normalizedY*settings.weatherRows()-.5f;
        int col=(int)Math.floor(x),row=(int)Math.floor(y);float tx=x-col,ty=y-row;
        int x0=Math.clamp(col,0,settings.weatherColumns()-1),x1=Math.clamp(col+1,0,settings.weatherColumns()-1);
        int y0=Math.clamp(row,0,settings.weatherRows()-1),y1=Math.clamp(row+1,0,settings.weatherRows()-1);
        float bottom=weight(x0,y0,type)*(1-tx)+weight(x1,y0,type)*tx;
        float top=weight(x0,y1,type)*(1-tx)+weight(x1,y1,type)*tx;
        return bottom*(1-ty)+top*ty;
    }
    public float average(WeatherType type) { float sum=0;for(var cell:weights)sum+=cell[type.ordinal()];return sum/weights.length; }
    public double time() { return time; }
    public List<Fire> fires() { return visibleFires; }
}
