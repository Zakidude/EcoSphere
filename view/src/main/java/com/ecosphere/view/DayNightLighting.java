package com.ecosphere.view;
/** Demonstrates a read-only presentation projection of WorldClock's cyclic day fraction. */
public final class DayNightLighting {
    /** Demonstrates immutable ambient/sun data shared by terrain, props and creatures. */
    public record Light(float red,float green,float blue,float entityRed,float entityGreen,float entityBlue,float shadowX,float shadowY,float shadowStrength) { }
    private final VisualSettings settings;
    public DayNightLighting(VisualSettings settings) { this.settings=settings; }
    public Light at(double fraction) {
        double f=fraction-Math.floor(fraction);
        if(!settings.lighting())f=settings.noonFraction();
        double[] times={0,settings.noonFraction(),settings.sunsetFraction(),settings.nightStartFraction(),settings.nightEndFraction(),1};
        int[] colors={settings.dawnColor(),settings.dayColor(),settings.duskColor(),settings.nightColor(),settings.nightColor(),settings.dawnColor()};
        int index=0;while(index<times.length-2 && f>times[index+1])index++;
        double t=(f-times[index])/(times[index+1]-times[index]);t=t*t*(3-2*t);
        int a=colors[index],b=colors[index+1];
        float r=(float)((((a>>16)&255)*(1-t)+((b>>16)&255)*t)/255),g=(float)((((a>>8)&255)*(1-t)+((b>>8)&255)*t)/255),blue=(float)(((a&255)*(1-t)+(b&255)*t)/255);
        float retain=settings.animalLightRetention();double sun=Math.PI*2*f;
        return new Light(r,g,blue,r+(1-r)*retain,g+(1-g)*retain,blue+(1-blue)*retain,
                (float)-Math.cos(sun),(float)(-settings.shadowNorthBias()-Math.sin(sun)*settings.shadowAltitudeScale()),(float)(settings.shadowNightStrength()+settings.shadowDayStrength()*Math.max(0,Math.sin(sun))));
    }
}
