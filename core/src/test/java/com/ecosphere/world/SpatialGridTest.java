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
    @Test void callerOwnedBufferIsClearedAndWorksBeyondWorldAndAfterRemoval() {
        var grid=new SpatialGrid();var a=new Rabbit(1,-50,-40);var b=new Rabbit(2,4097,4097);grid.insert(a);grid.insert(b);
        var scratch=new java.util.ArrayList<com.ecosphere.entity.LivingThing>();scratch.add(b);
        grid.queryRadiusInto(-50,-40,1,scratch);assertEquals(java.util.List.of(a),scratch);
        grid.remove(a);grid.queryRadiusInto(-50,-40,1,scratch);assertTrue(scratch.isEmpty());
        grid.queryRadiusInto(4097,4097,0,scratch);assertEquals(java.util.List.of(b),scratch);
    }
    @Test void directMasksMatchBruteForceAfterCrossingBucketsAndWorldEdges() {
        var random=new java.util.Random(7);var grid=new SpatialGrid();var entities=new java.util.ArrayList<Rabbit>();
        for(int id=1;id<=100;id++){var entity=new Rabbit(id,random.nextDouble()*4160-32,random.nextDouble()*4160-32);entities.add(entity);grid.insert(entity);}
        for(int tick=0;tick<100;tick++) {
            var moved=entities.get(tick%entities.size());moved.moveTo(random.nextDouble()*4160-32,random.nextDouble()*4160-32);grid.update(moved);
            double x=random.nextDouble()*4096,y=random.nextDouble()*4096,radius=100+random.nextDouble()*500;
            var expected=entities.stream().filter(e->(e.x()-x)*(e.x()-x)+(e.y()-y)*(e.y()-y)<=radius*radius).sorted(java.util.Comparator.comparingLong(Rabbit::id)).toList();
            assertEquals(expected,grid.queryRadius(x,y,radius));
        }
        for(var entity:entities)grid.remove(entity);assertTrue(grid.queryRadius(2048,2048,5000).isEmpty());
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
