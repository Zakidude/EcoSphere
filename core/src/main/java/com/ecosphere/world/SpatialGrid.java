package com.ecosphere.world;
import com.ecosphere.entity.LivingThing;
import java.util.*;
/** Demonstrates encapsulation of a spatial hash with incremental membership and local-only queries. */
public final class SpatialGrid {
    private static final Long[] WORLD_KEYS=new Long[256*256];
    static {for(int y=0;y<256;y++)for(int x=0;x<256;x++)WORLD_KEYS[y*256+x]=mixedKey(x,y);}
    private final double cellSize;
    private final Map<Long, LinkedHashSet<LivingThing>> cells = new HashMap<>();
    private final Map<LivingThing, Long> membership = new HashMap<>();
    private int lastQueryCandidateCount;
    public SpatialGrid() { this(16); }
    public SpatialGrid(double cellSize) {
        if (!Double.isFinite(cellSize) || cellSize <= 0) { throw new IllegalArgumentException("Invalid cell size"); }
        this.cellSize = cellSize;
    }
    public void insert(LivingThing entity) { update(Objects.requireNonNull(entity)); }
    public void remove(LivingThing entity) {
        Long key = membership.remove(entity);
        if (key != null) {
            var bucket = cells.get(key);
            bucket.remove(entity);
            if (bucket.isEmpty()) { cells.remove(key); }
        }
    }
    public void update(LivingThing entity) {
        Objects.requireNonNull(entity);
        Long key = key(cell(entity.x()), cell(entity.y()));
        Long old = membership.get(entity);
        if (old != null && old.longValue() == key) { return; }
        remove(entity);
        cells.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).add(entity);
        membership.put(entity, key);
    }
    public List<LivingThing> queryRadius(double x,double y,double radius) { return query(x,y,radius,true); }
    /** Owned temporary results for callers that perform their own deterministic ordering. */
    public List<LivingThing> queryRadiusUnordered(double x,double y,double radius) { return query(x,y,radius,false); }
    private List<LivingThing> query(double x, double y, double radius,boolean ordered) {
        if (!Double.isFinite(radius) || radius < 0) { throw new IllegalArgumentException("Invalid radius"); }
        int minX = cell(x - radius), maxX = cell(x + radius);
        int minY = cell(y - radius), maxY = cell(y + radius);
        List<LivingThing> result = new ArrayList<>();
        lastQueryCandidateCount = 0;
        for (long cy = minY; cy <= maxY; cy++) {
            for (long cx = minX; cx <= maxX; cx++) {
                var bucket = cells.get(key((int) cx, (int) cy));
                if (bucket == null) { continue; }
                for (LivingThing entity : bucket) {
                    lastQueryCandidateCount++;
                    if (entity.isAlive() && (entity.x()-x)*(entity.x()-x)+(entity.y()-y)*(entity.y()-y) <= radius*radius) { result.add(entity); }
                }
            }
        }
        if(ordered){result.sort(Comparator.comparingLong(LivingThing::id));return List.copyOf(result);}
        return result;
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
    private static Long key(int x,int y) { return x>=0&&y>=0&&x<256&&y<256 ? WORLD_KEYS[y*256+x] : mixedKey(x,y); }
    private static long mixedKey(int x, int y) {
        // Mix the packed coordinates: Long.hashCode otherwise reduces this to x XOR y,
        // producing heavily colliding buckets for a regular square of occupied cells.
        long value = ((long) x << 32) | (y & 0xffffffffL);
        value = (value ^ (value >>> 30)) * 0xbf58476d1ce4e5b9L;
        value = (value ^ (value >>> 27)) * 0x94d049bb133111ebL;
        return value ^ (value >>> 31);
    }
}
