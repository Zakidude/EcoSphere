package com.ecosphere.view;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.world.*;
import java.util.*;
import java.util.concurrent.CancellationException;
/** Demonstrates encapsulation of CPU-only sub-tile terrain painting, usable on a worker without GL. */
public final class TerrainPainter {
    /** Demonstrates exclusive transfer of completed worker pixel data to the render-thread resource owner. */
    public record Raster(int width,int pixelsPerTile,int[] rgba,List<DecorationGenerator.Decoration> decorations) { }
    /** Demonstrates encapsulation of a sampled terrain palette node and its stable variation. */
    private record Node(int rgb,Biome biome,double variation) { }
    private final TerrainGenerator terrain;
    private final long seed;
    private final VisualSettings settings;
    private final DecorationGenerator decorations;
    public TerrainPainter(TerrainGenerator terrain,long seed,VisualSettings settings) {
        this.terrain=terrain;this.seed=seed;this.settings=settings;decorations=new DecorationGenerator(terrain,seed,settings);
    }
    public Raster paint(int cx,int cy,VisualSettings.Quality quality) {
        int scale=settings.pixelsPerTile(quality),gutter=settings.gutter(),width=Chunk.size()*scale+2*gutter;
        // A two-tile halo supports a C2 cubic field, including matching filter gutters.
        Node[][] tiles=new Node[Chunk.size()+4][Chunk.size()+4];
        for(int y=0;y<tiles.length;y++)for(int x=0;x<tiles.length;x++) {
            int gx=cx*32+x-2,gy=cy*32+y-2;Tile tile=terrain.tileAt(gx,gy);
            tiles[x][y]=new Node(palette(tile),tile.biome(),(DecorationGenerator.noise(gx,gy,seed)-.5)*2*settings.tileVariation());
        }
        int[] pixels=new int[width*width],baseX=new int[width],baseY=new int[width];
        double[][] weightsX=new double[width][],weightsY=new double[width][];
        for(int i=0;i<width;i++) {
            double x=(i-gutter+.5)/scale-.5,y=(width-1-i-gutter+.5)/scale-.5;
            baseX[i]=(int)Math.floor(x)+1;baseY[i]=(int)Math.floor(y)+1;
            weightsX[i]=weights(x-Math.floor(x));weightsY[i]=weights(y-Math.floor(y));
        }
        for(int row=0;row<width;row++) {
            if(Thread.currentThread().isInterrupted())throw new CancellationException();
            for(int px=0;px<width;px++) {
                double x=cx*32+(px-gutter+.5)/scale,y=cy*32+(width-1-row-gutter+.5)/scale;
                pixels[row*width+px]=color(x,y,tiles,baseX[px],baseY[row],weightsX[px],weightsY[row],quality);
            }
        }
        return new Raster(width,scale,pixels,decorations.generate(cx,cy));
    }
    private int palette(Tile tile) {
        Biome biome=tile.biome();
        if(biome!=Biome.OCEAN)return (biome.red()<<16)|(biome.green()<<8)|biome.blue();
        double depth=smooth(Math.clamp((settings.coastLevel()-tile.elevation())/settings.coastLevel(),0,1));
        return mix(settings.shallowWater(),settings.deepWater(),depth);
    }
    private double[] weights(double t) {
        double blend=settings.borderBlendStrength(),v=1-t,t2=t*t,t3=t2*t;
        return new double[]{blend*v*v*v/6,blend*(3*t3-6*t2+4)/6+(1-blend)*v,
                blend*(-3*t3+3*t2+3*t+1)/6+(1-blend)*t,blend*t3/6};
    }
    private int color(double x,double y,Node[][] nodes,int ix,int iy,double[] wx,double[] wy,VisualSettings.Quality quality) {
        double red=0,green=0,blue=0,water=0,beach=0,variation=0;
        for(int cy=0;cy<4;cy++)for(int cx=0;cx<4;cx++) {
            Node node=nodes[ix+cx][iy+cy];double weight=wx[cx]*wy[cy];int rgb=node.rgb();
            red+=((rgb>>16)&255)*weight;green+=((rgb>>8)&255)*weight;blue+=(rgb&255)*weight;
            variation+=node.variation()*weight;
            if(node.biome()==Biome.OCEAN)water+=weight;
            if(node.biome()==Biome.BEACH)beach+=weight;
        }
        double foam=beach>0 ? 4*water*(1-water)*settings.foamStrength() : 0;
        int foamRgb=settings.foamColor();
        red=red*(1-foam)+((foamRgb>>16)&255)*foam;green=green*(1-foam)+((foamRgb>>8)&255)*foam;blue=blue*(1-foam)+(foamRgb&255)*foam;
        long tx=(long)Math.floor(x),ty=(long)Math.floor(y);
        double tileNoise=DecorationGenerator.noise(tx,ty,seed);
        // Smooth sub-tile noise plus sparse biome marks; neither x+y nor periodic diagonal functions are used.
        int scale=settings.pixelsPerTile(quality);long gx=(long)Math.floor(x*scale),gy=(long)Math.floor(y*scale);
        double grain=DecorationGenerator.noise(gx,gy,seed+93);
        Biome dominant=nodes[ix+(wx[2]>wx[1]?2:1)][iy+(wy[2]>wy[1]?2:1)].biome();
        int localX=(int)(gx-tx*scale),localY=(int)(gy-ty*scale);
        int bladeX=(int)(tileNoise*scale),bladeY=(int)(DecorationGenerator.noise(tx,ty,seed+12)*scale);
        double detail=switch(dominant) {
            case GRASSLAND,FOREST -> localX==bladeX && localY>=bladeY && localY<=bladeY+1 ? -.8 : (grain<.06 ? .4 : 0);
            case BEACH,DESERT -> (grain-.5)*.6;
            case SNOW -> grain>.96 ? 1 : (grain-.5)*.12;
            case MOUNTAIN -> (grain-.5)*1.3;
            case TUNDRA -> (grain-.5)*.5;
            case OCEAN -> (grain-.5)*.15;
        };
        double factor=1+variation+detail*settings.detailAmplitude(quality);
        return ((int)Math.clamp(red*factor,0,255)<<24)|((int)Math.clamp(green*factor,0,255)<<16)|((int)Math.clamp(blue*factor,0,255)<<8)|255;
    }
    private static double smooth(double t) { return t*t*(3-2*t); }
    private static int mix(int a,int b,double t) {
        int r=(int)(((a>>16)&255)*(1-t)+((b>>16)&255)*t),g=(int)(((a>>8)&255)*(1-t)+((b>>8)&255)*t),blue=(int)((a&255)*(1-t)+(b&255)*t);
        return (r<<16)|(g<<8)|blue;
    }
}
