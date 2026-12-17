package com.ecosphere.world;
import com.ecosphere.gen.TerrainGenerator;
import java.util.*;
/** Demonstrates encapsulation of a derived per-chunk shoreline index, shared by all animals in a world. */
public final class WaterLookup {
    /** Immutable walkable tile center adjacent to ocean water. */
    public record Shore(double x,double y) { }
    private static final int CHUNK_SIZE=32,WORLD_SIZE=4096;
    private final TerrainGenerator terrain;
    private final Map<Integer,int[]> chunks=new HashMap<>();
    private final ArrayDeque<Integer> pending=new ArrayDeque<>();
    private final boolean[] queued=new boolean[128*128];
    /** Enqueues pure derived work in stable spawn order; never changes search results or consumes RNG. */
    public void prepareNear(double x,double y,double radius) {
        int minX=Math.max(0,(int)Math.floor((x-radius)/CHUNK_SIZE)),maxX=Math.min(127,(int)((x+radius)/CHUNK_SIZE));
        int minY=Math.max(0,(int)Math.floor((y-radius)/CHUNK_SIZE)),maxY=Math.min(127,(int)((y+radius)/CHUNK_SIZE));
        for(int cy=minY;cy<=maxY;cy++)for(int cx=minX;cx<=maxX;cx++){int key=cy*128+cx;if(!queued[key]){queued[key]=true;pending.addLast(key);}}
    }
    /** Queues uninhabited regions too, so later migration cannot trigger a large cold search. */
    public void prepareRemainder() {for(int key=0;key<queued.length;key++)if(!queued[key]){queued[key]=true;pending.addLast(key);}}
    /** A fixed deterministic work budget amortizes cold shoreline sampling before animals become thirsty. */
    public void warmNext(int budget) { if(budget<0)throw new IllegalArgumentException("Negative warmup budget");while(budget-->0&&!pending.isEmpty())chunks.computeIfAbsent(pending.removeFirst(),this::build); }

    public WaterLookup(TerrainGenerator terrain) { this.terrain=Objects.requireNonNull(terrain); }
    public Optional<Shore> nearest(double x,double y,double radius) {
        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(radius)||radius<0)throw new IllegalArgumentException("Invalid water search");
        int minX=Math.max(0,(int)Math.floor((x-radius)/CHUNK_SIZE)),maxX=Math.min(127,(int)((x+radius)/CHUNK_SIZE));
        int minY=Math.max(0,(int)Math.floor((y-radius)/CHUNK_SIZE)),maxY=Math.min(127,(int)((y+radius)/CHUNK_SIZE));
        double best=radius*radius;int selected=-1;
        for(int cy=minY;cy<=maxY;cy++)for(int cx=minX;cx<=maxX;cx++) {
            double closestX=Math.clamp(x,cx*CHUNK_SIZE+.5,(cx+1)*CHUNK_SIZE-.5),closestY=Math.clamp(y,cy*CHUNK_SIZE+.5,(cy+1)*CHUNK_SIZE-.5);
            if((closestX-x)*(closestX-x)+(closestY-y)*(closestY-y)>best)continue;
            for(int point:chunks.computeIfAbsent(cy*128+cx,this::build)) {
                double px=(point%WORLD_SIZE)+.5,py=(point/WORLD_SIZE)+.5,d=(px-x)*(px-x)+(py-y)*(py-y);
                if(d<best || (d==best && (selected<0||point<selected))){best=d;selected=point;}
            }
        }
        return selected<0?Optional.empty():Optional.of(new Shore(selected%WORLD_SIZE+.5,selected/WORLD_SIZE+.5));
    }
    private int[] build(int key) {
        int ox=key%128*CHUNK_SIZE,oy=key/128*CHUNK_SIZE;
        TerrainSurface[] surfaces=new TerrainSurface[34*34];
        for(int y=-1;y<=32;y++)for(int x=-1;x<=32;x++)surfaces[(y+1)*34+x+1]=ox+x<0||oy+y<0||ox+x>=WORLD_SIZE||oy+y>=WORLD_SIZE?null:terrain.surfaceAt(ox+x,oy+y);
        int[] points=new int[CHUNK_SIZE*CHUNK_SIZE];int count=0;
        for(int y=0;y<32;y++)for(int x=0;x<32;x++) {
            int p=(y+1)*34+x+1;TerrainSurface biome=surfaces[p];
            if(biome!=TerrainSurface.WATER && biome!=TerrainSurface.MOUNTAIN && (surfaces[p-1]==TerrainSurface.WATER||surfaces[p+1]==TerrainSurface.WATER||surfaces[p-34]==TerrainSurface.WATER||surfaces[p+34]==TerrainSurface.WATER))points[count++]=(oy+y)*WORLD_SIZE+ox+x;
        }
        return Arrays.copyOf(points,count);
    }
    public int cachedChunkCount() { return chunks.size(); }
}
