package com.ecosphere.world;

import com.ecosphere.gen.TerrainGenerator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Demonstrates encapsulation and composition with a bounded LRU cache and Observer eviction callbacks.
 * All methods belong to the calling thread; no generation runs in the background.
 */
public final class ChunkManager {
    private static final int DEFAULT_MAX_CHUNKS = 512;
    private final TerrainGenerator generator;
    private final int maxChunks;
    private final LinkedHashMap<Long, Chunk> chunks = new LinkedHashMap<>(16, 0.75f, true);
    private final LinkedHashSet<Long> pending = new LinkedHashSet<>();
    private final List<Consumer<Chunk>> evictionListeners = new ArrayList<>();

    public ChunkManager(TerrainGenerator generator) {
        this(generator, DEFAULT_MAX_CHUNKS);
    }

    public ChunkManager(TerrainGenerator generator, int maxChunks) {
        this.generator = Objects.requireNonNull(generator, "generator");
        if (maxChunks < 1) { throw new IllegalArgumentException("Cache capacity must be positive"); }
        this.maxChunks = maxChunks;
    }

    /** Returns a cached chunk, generating synchronously on a miss. */
    public Chunk getChunk(int cx, int cy) {
        long key = key(cx, cy);
        pending.remove(key);
        Chunk chunk = chunks.get(key);
        if (chunk == null) {
            chunk = new Chunk(generator, cx, cy);
            chunks.put(key, chunk);
            if (chunks.size() > maxChunks) {
                notifyEviction(chunks.pollFirstEntry().getValue());
            }
        }
        return chunk;
    }

    /** Returns only already loaded data and marks a hit as recently used. Never generates. */
    public Optional<Chunk> cachedChunk(int cx, int cy) {
        return Optional.ofNullable(chunks.get(key(cx, cy)));
    }

    /**
     * Returns an immutable row-major snapshot, generating all missing chunks synchronously.
     * Tile bounds are half-open: [minX, maxX) and [minY, maxY). Empty rectangles return no chunks.
     * A snapshot may exceed cache capacity; the most recently accessed chunks remain cached.
     * Interactive renderers should use requestChunksInRect and generatePending instead.
     */
    public List<Chunk> chunksInRect(int minX, int minY, int maxX, int maxY) {
        List<Chunk> result = new ArrayList<>();
        for (long key : keysInRect(minX, minY, maxX, maxY)) {
            result.add(getChunk(chunkX(key), chunkY(key)));
        }
        return List.copyOf(result);
    }

    /**
     * Replaces the pending queue with missing chunks in the current half-open tile rectangle.
     * Cancels stale requests after a pan or zoom and refreshes visible cached chunks in the LRU.
     */
    public void requestChunksInRect(int minX, int minY, int maxX, int maxY) {
        List<Long> wanted = keysInRect(minX, minY, maxX, maxY);
        pending.clear();
        for (long key : wanted) {
            if (chunks.get(key) == null) { pending.add(key); }
        }
    }

    /** Generates no more than the supplied number of pending chunks; returns the number generated. */
    public int generatePending(int limit) {
        if (limit < 0) { throw new IllegalArgumentException("Generation limit must be nonnegative"); }
        int generated = 0;
        while (generated < limit && !pending.isEmpty()) {
            long key = pending.removeFirst();
            getChunk(chunkX(key), chunkY(key));
            generated++;
        }
        return generated;
    }

    /** Listeners run on the calling thread after a chunk leaves the cache. */
    public void addEvictionListener(Consumer<Chunk> listener) {
        evictionListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void removeEvictionListener(Consumer<Chunk> listener) {
        evictionListeners.remove(listener);
    }

    /** Releases all cached chunks, notifies listeners, and cancels pending generation. */
    public void clear() {
        pending.clear();
        while (!chunks.isEmpty()) { notifyEviction(chunks.pollFirstEntry().getValue()); }
    }

    public int loadedChunkCount() { return chunks.size(); }
    public int pendingChunkCount() { return pending.size(); }
    public int maxChunks() { return maxChunks; }

    private void notifyEviction(Chunk chunk) {
        for (Consumer<Chunk> listener : List.copyOf(evictionListeners)) { listener.accept(chunk); }
    }

    private static List<Long> keysInRect(int minX, int minY, int maxX, int maxY) {
        if (minX > maxX || minY > maxY) {
            throw new IllegalArgumentException("Rectangle bounds are reversed");
        }
        List<Long> result = new ArrayList<>();
        if (minX == maxX || minY == maxY) { return result; }
        int firstX = Math.floorDiv(minX, Chunk.size());
        int firstY = Math.floorDiv(minY, Chunk.size());
        int lastX = Math.floorDiv(maxX - 1, Chunk.size());
        int lastY = Math.floorDiv(maxY - 1, Chunk.size());
        for (int cy = firstY; cy <= lastY; cy++) {
            for (int cx = firstX; cx <= lastX; cx++) { result.add(key(cx, cy)); }
        }
        return result;
    }

    private static long key(int cx, int cy) { return ((long) cx << 32) | (cy & 0xffffffffL); }
    private static int chunkX(long key) { return (int) (key >> 32); }
    private static int chunkY(long key) { return (int) key; }
}
