package com.ecosphere.world;

import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.gen.TerrainGenerator;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** Demonstrates encapsulation and Observer contracts by testing bounded chunk ownership and scheduling. */
class ChunkManagerTest {
    @Test
    void sameCoordinatesReuseCachedInstanceAndDefaultCapacityIs512() {
        ChunkManager manager = new ChunkManager(new TerrainGenerator(42));
        assertEquals(512, manager.maxChunks());
        assertTrue(manager.cachedChunk(0, 0).isEmpty());
        assertEquals(0, manager.loadedChunkCount());
        Chunk first = manager.getChunk(0, 0);
        assertSame(first, manager.getChunk(0, 0));
        assertSame(first, manager.cachedChunk(0, 0).orElseThrow());
        assertEquals(1, manager.loadedChunkCount());
    }

    @Test
    void evictsLeastRecentlyUsedAndNotifiesWithExactChunk() {
        ChunkManager manager = new ChunkManager(new TerrainGenerator(42), 2);
        List<Chunk> evicted = new ArrayList<>();
        manager.addEvictionListener(evicted::add);
        Chunk first = manager.getChunk(0, 0);
        Chunk second = manager.getChunk(1, 0);
        assertSame(first, manager.getChunk(0, 0)); // First becomes most recently used.
        manager.getChunk(2, 0);
        assertEquals(List.of(second), evicted);
        assertEquals(2, manager.loadedChunkCount());
        assertTrue(manager.cachedChunk(1, 0).isEmpty());
        assertSame(first, manager.cachedChunk(0, 0).orElseThrow());
        manager.getChunk(3, 0);
        assertSame(first, manager.cachedChunk(0, 0).orElseThrow()); // A cached-only read also touches LRU.
    }

    @Test
    void halfOpenRectanglesHandleBoundariesNegativeCoordinatesAndEmptyAreas() {
        ChunkManager manager = new ChunkManager(new TerrainGenerator(42));
        assertEquals(1, manager.chunksInRect(0, 0, 32, 32).size());
        List<Chunk> crossing = manager.chunksInRect(31, 31, 33, 33);
        assertEquals(4, crossing.size());
        assertChunkCoordinates(crossing.get(0), 0, 0);
        assertChunkCoordinates(crossing.get(1), 1, 0);
        assertChunkCoordinates(crossing.get(2), 0, 1);
        assertChunkCoordinates(crossing.get(3), 1, 1);
        List<Chunk> negative = manager.chunksInRect(-32, -32, 0, 0);
        assertEquals(1, negative.size());
        assertChunkCoordinates(negative.getFirst(), -1, -1);
        assertEquals(4, manager.chunksInRect(-1, -1, 1, 1).size());
        assertTrue(manager.chunksInRect(0, 0, 0, 32).isEmpty());
        assertTrue(manager.chunksInRect(0, -2, 32, -2).isEmpty());
        assertThrows(UnsupportedOperationException.class, crossing::clear);
    }

    @Test
    void rectangleSnapshotCanExceedCacheCapacity() {
        ChunkManager manager = new ChunkManager(new TerrainGenerator(42), 1);
        List<Chunk> snapshot = manager.chunksInRect(0, 0, 64, 32);
        assertEquals(2, snapshot.size());
        assertEquals(1, manager.loadedChunkCount());
        assertEquals(new TerrainGenerator(42).tileAt(0, 0), snapshot.getFirst().tileAt(0, 0));
        assertSame(snapshot.getLast(), manager.cachedChunk(1, 0).orElseThrow());
    }

    @Test
    void regeneratedChunksAreIdenticalRegardlessOfAccessOrder() {
        TerrainGenerator terrain = new TerrainGenerator(42);
        ChunkManager manager = new ChunkManager(terrain, 1);
        Chunk original = manager.getChunk(-2, 3);
        manager.getChunk(80, 20);
        Chunk regenerated = manager.getChunk(-2, 3);
        Chunk otherOrder = new ChunkManager(new TerrainGenerator(42)).getChunk(-2, 3);
        assertNotSame(original, regenerated);
        for (int x = 0; x < Chunk.size(); x++) {
            for (int y = 0; y < Chunk.size(); y++) {
                assertEquals(original.tileAt(x, y), regenerated.tileAt(x, y));
                assertEquals(otherOrder.tileAt(x, y), regenerated.tileAt(x, y));
                assertEquals(terrain.tileAt(-64 + x, 96 + y), regenerated.tileAt(x, y));
            }
        }
    }

    @Test
    void generationBudgetIsBoundedAndRequestsDoNotGenerateSynchronously() {
        ChunkManager manager = new ChunkManager(new TerrainGenerator(42));
        manager.requestChunksInRect(0, 0, 128, 32);
        manager.requestChunksInRect(0, 0, 128, 32); // Repeating a frame must not duplicate requests.
        assertEquals(0, manager.loadedChunkCount());
        assertEquals(4, manager.pendingChunkCount());
        assertEquals(0, manager.generatePending(0));
        assertEquals(2, manager.generatePending(2));
        assertEquals(2, manager.loadedChunkCount());
        assertEquals(2, manager.pendingChunkCount());
        manager.requestChunksInRect(0, 0, 128, 32);
        assertEquals(2, manager.pendingChunkCount());
        assertEquals(2, manager.generatePending(20));
        assertEquals(0, manager.pendingChunkCount());
        assertEquals(0, manager.generatePending(2));
    }

    @Test
    void panCancelsStaleRequestsAndSynchronousLoadsRemovePendingEntries() {
        ChunkManager manager = new ChunkManager(new TerrainGenerator(42));
        manager.requestChunksInRect(0, 0, 128, 32);
        manager.requestChunksInRect(-64, -32, 0, 0);
        assertEquals(2, manager.pendingChunkCount());
        manager.getChunk(-2, -1);
        assertEquals(1, manager.pendingChunkCount());
        assertEquals(1, manager.generatePending(2));
        assertTrue(manager.cachedChunk(0, 0).isEmpty());
        assertTrue(manager.cachedChunk(-1, -1).isPresent());
        manager.requestChunksInRect(0, 0, 128, 32);
        manager.requestChunksInRect(0, 0, 0, 0);
        assertEquals(0, manager.pendingChunkCount());
    }

    @Test
    void clearNotifiesObserversAndRemovalStopsNotifications() {
        ChunkManager manager = new ChunkManager(new TerrainGenerator(42), 2);
        List<Chunk> evicted = new ArrayList<>();
        Consumer<Chunk> listener = evicted::add;
        manager.addEvictionListener(listener);
        Chunk first = manager.getChunk(0, 0);
        Chunk second = manager.getChunk(1, 0);
        manager.requestChunksInRect(0, 0, 96, 32);
        manager.clear();
        assertEquals(List.of(first, second), evicted);
        assertEquals(0, manager.loadedChunkCount());
        assertEquals(0, manager.pendingChunkCount());
        manager.removeEvictionListener(listener);
        manager.getChunk(0, 0);
        manager.clear();
        assertEquals(2, evicted.size());
    }

    @Test
    void validatesCapacityBoundsAndBudget() {
        assertThrows(NullPointerException.class, () -> new ChunkManager(null));
        assertThrows(IllegalArgumentException.class, () -> new ChunkManager(new TerrainGenerator(42), 0));
        ChunkManager manager = new ChunkManager(new TerrainGenerator(42));
        assertThrows(IllegalArgumentException.class, () -> manager.chunksInRect(32, 0, 0, 32));
        assertThrows(IllegalArgumentException.class, () -> manager.requestChunksInRect(0, 32, 32, 0));
        assertThrows(IllegalArgumentException.class, () -> manager.generatePending(-1));
        assertThrows(NullPointerException.class, () -> manager.addEvictionListener(null));
    }

    private static void assertChunkCoordinates(Chunk chunk, int x, int y) {
        assertEquals(x, chunk.chunkX());
        assertEquals(y, chunk.chunkY());
    }
}
