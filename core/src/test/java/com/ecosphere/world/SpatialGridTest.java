package com.ecosphere.world;
import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.species.Rabbit;
import com.ecosphere.species.Grass;
import org.junit.jupiter.api.Test;

/** Demonstrates spatial-index encapsulation with membership, exact geometry, and locality checks. */
class SpatialGridTest {
    @Test void insertMoveRemoveAndNegativeBoundaryQueries() {
        SpatialGrid grid = new SpatialGrid();
        Rabbit a = new Rabbit(1, -0.1, 0), b = new Rabbit(2, 16, 0);
        grid.insert(a); grid.insert(a); grid.insert(b);
        assertEquals(2, grid.size());
        assertEquals(java.util.List.of(a), grid.queryRadius(0, 0, 1));
        assertEquals(java.util.List.of(a, b), grid.queryRadius(0, 0, 16));
        a.moveTo(32, 0); grid.update(a);
        assertTrue(grid.queryRadius(0, 0, 1).isEmpty());
        assertEquals(java.util.List.of(a), grid.queryRadius(32, 0, 0));
        a.die();
        assertTrue(grid.queryRadius(32, 0, 0).isEmpty());
        grid.remove(a); grid.remove(a);
        assertEquals(1, grid.size());
        assertThrows(IllegalArgumentException.class, () -> grid.queryRadius(0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new SpatialGrid(0));
    }
    @Test void queriesInspectOnlyIntersectingBucketsRatherThanAllEntities() {
        SpatialGrid grid = new SpatialGrid(16);
        var nearby = new Grass(1, 1, 1); grid.insert(nearby);
        for (int i = 2; i <= 10000; i++) { grid.insert(new Grass(i, 1000 + i * 16, 1000)); }
        assertEquals(java.util.List.of(nearby), grid.queryRadius(0, 0, 2));
        assertEquals(1, grid.lastQueryCandidateCount());
        assertEquals(10000, grid.size());
        assertThrows(UnsupportedOperationException.class, () -> grid.queryRadius(0, 0, 2).clear());
    }
}
