package com.ecosphere.world;
import com.ecosphere.entity.LivingThing;
import java.util.*;
/** Demonstrates encapsulation of a spatial hash with incremental membership and local-only queries. */
public final class SpatialGrid {
    private static final Long[] WORLD_KEYS=new Long[256*256];
    static {for(int y=0;y<256;y++)for(int x=0;x<256;x++)WORLD_KEYS[y*256+x]=mixedKey(x,y);}
    private final double cellSize;
    private final Map<Long, ArrayList<LivingThing>> cells = new HashMap<>();
    /** Reused membership record also identifies the direct bucket when an entity has already moved. */
    private static final class Membership {private Long key;private int slot;private ArrayList<LivingThing> bucket;}
    private final Map<LivingThing,Membership> membership=new HashMap<>();
    @SuppressWarnings("unchecked")
    private final ArrayList<LivingThing>[] direct=(ArrayList<LivingThing>[])new ArrayList<?>[256*256];
    private final int[] rowMasks=new int[256*16];
    private int lastQueryCandidateCount;
    private int occupiedMinX=Integer.MAX_VALUE,occupiedMinY=Integer.MAX_VALUE,occupiedMaxX=Integer.MIN_VALUE,occupiedMaxY=Integer.MIN_VALUE;
    public SpatialGrid() { this(16); }
    public SpatialGrid(double cellSize) {
        if (!Double.isFinite(cellSize) || cellSize <= 0) { throw new IllegalArgumentException("Invalid cell size"); }
        this.cellSize = cellSize;
    }
    public void insert(LivingThing entity) { update(Objects.requireNonNull(entity)); }
    public void remove(LivingThing entity) {var previous=membership.remove(entity);if(previous!=null)detach(entity,previous);}
    private void detach(LivingThing entity,Membership previous) {
        previous.bucket.remove(entity);
        if(previous.bucket.isEmpty()) {
            cells.remove(previous.key);
            if(previous.slot>=0){direct[previous.slot]=null;int x=previous.slot%256,y=previous.slot/256;rowMasks[y*16+x/16]&=~(1<<(x%16));}
        }
    }
    public void update(LivingThing entity) {
        Objects.requireNonNull(entity);int cx=cell(entity.x()),cy=cell(entity.y());Long key=key(cx,cy);
        var previous=membership.get(entity);if(previous!=null&&previous.key.longValue()==key.longValue())return;
        if(previous==null){previous=new Membership();membership.put(entity,previous);}else detach(entity,previous);
        var bucket=cells.computeIfAbsent(key,ignored->new ArrayList<>(2));bucket.add(entity);
        int slot=cx>=0&&cx<256&&cy>=0&&cy<256?cy*256+cx:-1;
        previous.key=key;previous.slot=slot;previous.bucket=bucket;
        if(slot>=0){direct[slot]=bucket;rowMasks[cy*16+cx/16]|=1<<(cx%16);}
        occupiedMinX=Math.min(occupiedMinX,cx);occupiedMaxX=Math.max(occupiedMaxX,cx);
        occupiedMinY=Math.min(occupiedMinY,cy);occupiedMaxY=Math.max(occupiedMaxY,cy);
    }
    public List<LivingThing> queryRadius(double x,double y,double radius) { return query(x,y,radius,true); }
    /** Owned temporary results for callers that perform their own deterministic ordering. */
    public List<LivingThing> queryRadiusUnordered(double x,double y,double radius) { return query(x,y,radius,false); }
    private List<LivingThing> query(double x,double y,double radius,boolean ordered) {
        var result=new ArrayList<LivingThing>();queryRadiusInto(x,y,radius,result);
        if(ordered){result.sort(Comparator.comparingLong(LivingThing::id));return List.copyOf(result);}
        return result;
    }
    /** Fills a caller-owned scratch buffer; no result list is allocated in the simulation hot path. */
    public void queryRadiusInto(double x,double y,double radius,List<LivingThing> result) {
        if(!Double.isFinite(radius)||radius<0)throw new IllegalArgumentException("Invalid radius");
        result.clear();lastQueryCandidateCount=0;
        int minX=Math.max(cell(x-radius),occupiedMinX),maxX=Math.min(cell(x+radius),occupiedMaxX);
        int minY=Math.max(cell(y-radius),occupiedMinY),maxY=Math.min(cell(y+radius),occupiedMaxY);
        double squared=radius*radius;
        if(minX>=0&&maxX<256&&minY>=0&&maxY<256) {
            for(int cy=minY;cy<=maxY;cy++)for(int block=minX/16;block<=maxX/16;block++) {
                int left=Math.max(0,minX-block*16),right=Math.min(15,maxX-block*16);
                int mask=rowMasks[cy*16+block]&(0xffff<<left)&(0xffff>>>(15-right));
                while(mask!=0){int bit=Integer.numberOfTrailingZeros(mask);mask&=mask-1;scan(direct[cy*256+block*16+bit],x,y,squared,result);}
            }
        }else {
            for(long cy=minY;cy<=maxY;cy++)for(long cx=minX;cx<=maxX;cx++) {
                var bucket=cells.get(key((int)cx,(int)cy));if(bucket!=null)scan(bucket,x,y,squared,result);
            }
        }
    }
    private void scan(ArrayList<LivingThing> bucket,double x,double y,double squared,List<LivingThing> result) {
        for(int index=0;index<bucket.size();index++){var entity=bucket.get(index);lastQueryCandidateCount++;if(entity.isAlive()&&(entity.x()-x)*(entity.x()-x)+(entity.y()-y)*(entity.y()-y)<=squared)result.add(entity);}
    }
    public int size() { return membership.size(); }
    public int lastQueryCandidateCount() { return lastQueryCandidateCount; }
    private int cell(double value) {
        double coordinate = Math.floor(value / cellSize);
        if (!Double.isFinite(coordinate) || coordinate < Integer.MIN_VALUE || coordinate > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Coordinate exceeds grid range");
        }
        return (int) coordinate;
    }
    private static Long key(int x,int y) { if(x>=0&&y>=0&&x<256&&y<256)return WORLD_KEYS[y*256+x];return Long.valueOf(mixedKey(x,y)); }
    private static long mixedKey(int x, int y) {
        // Mix the packed coordinates: Long.hashCode otherwise reduces this to x XOR y,
        // producing heavily colliding buckets for a regular square of occupied cells.
        long value = ((long) x << 32) | (y & 0xffffffffL);
        value = (value ^ (value >>> 30)) * 0xbf58476d1ce4e5b9L;
        value = (value ^ (value >>> 27)) * 0x94d049bb133111ebL;
        return value ^ (value >>> 31);
    }
}
