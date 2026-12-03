package com.ecosphere.view;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.world.*;
import java.util.*;
/** Demonstrates deterministic view-only composition: props have no core identity, collision, or lifecycle. */
public final class DecorationGenerator {
    /** Demonstrates a closed procedural prop vocabulary. */
    public enum Kind { TREE, CACTUS, ROCK, FLOWERS, SNOW }
    /** Demonstrates an immutable presentation prop. */
    public record Decoration(long id,Kind kind,double x,double y,float size) { }
    private final TerrainGenerator terrain;
    private final long seed;
    private final VisualSettings settings;
    public DecorationGenerator(TerrainGenerator terrain,long seed,VisualSettings settings) { this.terrain=terrain;this.seed=seed;this.settings=settings; }
    public List<Decoration> generate(int cx,int cy) {
        List<Decoration> props=new ArrayList<>();int cell=settings.propCellSize();
        for(int y=0;y<Chunk.size()/cell;y++)for(int x=0;x<Chunk.size()/cell;x++) {
            int gx=cx*(Chunk.size()/cell)+x,gy=cy*(Chunk.size()/cell)+y;
            double px=gx*cell+cell*(settings.propJitterInset()+settings.propJitterRange()*noise(gx,gy,seed));
            double py=gy*cell+cell*(settings.propJitterInset()+settings.propJitterRange()*noise(gx,gy,seed+17));
            if(px<0 || py<0 || px>=4096 || py>=4096)continue;
            Biome biome=terrain.tileAt((int)px,(int)py).biome();
            if(noise(gx,gy,seed+31)>=settings.propProbability(biome))continue;
            Kind kind=switch(biome) {case FOREST->Kind.TREE;case DESERT->Kind.CACTUS;case MOUNTAIN->Kind.ROCK;case GRASSLAND->Kind.FLOWERS;case TUNDRA->Kind.SNOW;default->throw new IllegalStateException();};
            float base=settings.propSize(kind);
            props.add(new Decoration(((long)gx<<32)|(gy&0xffffffffL),kind,px,py,base*(settings.propScaleMin()+(float)noise(gx,gy,seed+61)*settings.propScaleRange())));
        }
        return List.copyOf(props);
    }
    /** Independent coordinate hashing avoids coherent diagonal lattice bands in terrain detail. */
    public static double noise(long x,long y,long seed) {
        long value=seed+x*0x9e3779b97f4a7c15L+y*0x632be59bd9b4e019L;
        value=(value^(value>>>30))*0xbf58476d1ce4e5b9L;value=(value^(value>>>27))*0x94d049bb133111ebL;
        return ((value^(value>>>31))>>>11)*0x1.0p-53;
    }
}
