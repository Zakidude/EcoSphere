package com.ecosphere.sim;

import com.ecosphere.entity.LivingThing;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.species.SpeciesType;
import com.ecosphere.world.ChunkManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/** Demonstrates composition, dependency injection, and polymorphic updates in a fixed-step simulation. */
public final class Simulation {
    private static final double STEP = 1.0 / 20;
    private static final double CENTER = 2048;
    private static final double SPAWN_RADIUS = 300;
    private final TerrainGenerator terrain;
    private final ChunkManager chunks;
    private final Random random;
    private final EntityFactory factory;
    private final com.ecosphere.world.SpatialGrid grid = new com.ecosphere.world.SpatialGrid();
    private double totalTickNanos;
    private long measuredTicks;
    private final List<LivingThing> entities = new ArrayList<>();
    private final List<LivingThing> readOnlyEntities = Collections.unmodifiableList(entities);
    private final com.ecosphere.event.EventBus events = new com.ecosphere.event.EventBus();
    private final PopulationTracker tracker = new PopulationTracker(10);
    private final java.util.Set<Long> usedIds = new java.util.HashSet<>();
    private double eventTime;
    private double accumulator;
    private double speed = 1;
    private boolean paused;
    private long steps;

    public Simulation(TerrainGenerator terrain, ChunkManager chunks, Random random) {
        this.terrain = Objects.requireNonNull(terrain);
        this.chunks = Objects.requireNonNull(chunks);
        this.random = Objects.requireNonNull(random);
        factory = new EntityFactory(random);
        events.subscribe(tracker);
        WorldClock.getInstance().setTime(0);
    }

    /** Seeds one initial population, sampling terrain directly without filling the chunk cache. */
    public void populate() {
        if (!entities.isEmpty() || steps != 0) { throw new IllegalStateException("Population already initialized"); }
        for (SpeciesType type : SpeciesType.values()) { spawn(type, com.ecosphere.species.SpeciesConfig.forType(type).initialCount()); }
        tracker.record(0);
    }

    private void spawn(SpeciesType type, int count) {
        LivingThing candidate = factory.create(type, CENTER, CENTER);
        int remaining = count;
        for (int attempt = 0; remaining > 0 && attempt < count * 1000; attempt++) {
            double dx = (random.nextDouble() * 2 - 1) * SPAWN_RADIUS;
            double dy = (random.nextDouble() * 2 - 1) * SPAWN_RADIUS;
            if (dx * dx + dy * dy > SPAWN_RADIUS * SPAWN_RADIUS) { continue; }
            double x = CENTER + dx;
            double y = CENTER + dy;
            if (candidate.habitat().contains(terrain.tileAt((int) x, (int) y).biome())) {
                LivingThing entity = factory.create(type, x, y);
                addEntity(entity);
                remaining--;
            }
        }
        if (remaining != 0) { throw new IllegalStateException("Insufficient suitable habitat for " + type); }
    }

    public void addEntity(LivingThing entity) {
        Objects.requireNonNull(entity);
        if (usedIds.contains(entity.id())) { throw new IllegalArgumentException("Duplicate entity ID"); }
        if (tracker.counts().get(entity.species()) >= entity.config().hardCap()) {
            throw new IllegalStateException("Species population cap reached");
        }
        usedIds.add(entity.id());
        factory.reserveIdsThrough(entity.id());
        entity.configureReproduction(() -> offspringNear(entity));
        entities.add(entity);
        grid.insert(entity);
        events.publish(new com.ecosphere.event.SimEvent(com.ecosphere.event.SimEvent.Type.BORN,
                eventTime,entity.id(),entity.species(),null,0));
    }

    /** Read-only spawn validation shared by the UI preview and the spawn command. */
    public boolean canSpawn(SpeciesType type, double x, double y) {
        Objects.requireNonNull(type, "type");
        if (!Double.isFinite(x) || !Double.isFinite(y) || x < 0 || y < 0 || x >= 4096 || y >= 4096) { return false; }
        var config = com.ecosphere.species.SpeciesConfig.forType(type);
        return tracker.counts().get(type) < config.hardCap()
                && config.habitat().contains(terrain.tileAt((int) Math.floor(x), (int) Math.floor(y)).biome());
    }

    /** Creates an adult-sized entity only on suitable terrain and below its species cap. Invalid attempts consume no RNG. */
    public java.util.Optional<LivingThing> spawn(SpeciesType type, double x, double y) {
        if (!canSpawn(type, x, y)) { return java.util.Optional.empty(); }
        LivingThing entity = factory.create(type, x, y);
        addEntity(entity);
        return java.util.Optional.of(entity);
    }

    /** Immediately removes an owned entity, notifying observers before it leaves the list, including while paused. */
    public boolean remove(LivingThing entity) {
        if (entity == null || !entities.contains(entity)) { return false; }
        if (entity.isAlive()) { entity.die(com.ecosphere.entity.DeathCause.REMOVED); }
        events.publish(new com.ecosphere.event.SimEvent(com.ecosphere.event.SimEvent.Type.DIED,
                steps * STEP, entity.id(), entity.species(), entity.deathCause(), 0));
        grid.remove(entity);
        entities.remove(entity);
        return true;
    }

    /** Uses spatial buckets and exact distance; equal-distance results prefer the lower entity ID. */
    public java.util.Optional<LivingThing> findNearest(double x, double y, double radius) {
        return grid.queryRadius(x, y, radius).stream().min(java.util.Comparator
                .comparingDouble((LivingThing entity) -> Math.hypot(entity.x() - x, entity.y() - y))
                .thenComparingLong(LivingThing::id));
    }

    private LivingThing offspringNear(LivingThing parent) {
        var c=parent.config();
        if (tracker.counts().get(parent.species())>=c.hardCap()) { return null; }
        long neighbors=grid.queryRadius(parent.x(),parent.y(),c.densityRadius()).stream()
                .filter(e->e.species()==parent.species()).count();
        if (neighbors>=c.densityCap()) { return null; }
        for(int attempt=0;attempt<c.spawnAttempts();attempt++) {
            double angle=random.nextDouble()*Math.PI*2;
            double distance=random.nextDouble()*c.spawnRadius();
            double x=parent.x()+Math.cos(angle)*distance, y=parent.y()+Math.sin(angle)*distance;
            if(x<0 || y<0 || x>=4096 || y>=4096 || !parent.habitat().contains(terrain.tileAt((int)x,(int)y).biome())) { continue; }
            LivingThing child=factory.create(parent.species(),x,y);
            child.initializeBaby();
            addEntity(child);
            return child;
        }
        return null;
    }

    /** Advances all accumulated time; pause preserves the fractional remainder. */
    public void advance(double realSeconds) {
        if (!Double.isFinite(realSeconds) || realSeconds < 0 || !Double.isFinite(realSeconds * speed + accumulator)) {
            throw new IllegalArgumentException("Invalid elapsed time");
        }
        if (paused) { return; }
        tracker.record(steps*STEP);
        accumulator += realSeconds * speed;
        while (accumulator + 1e-12 >= STEP) {
            long start = System.nanoTime();
            eventTime=(steps+1)*STEP;
            for (LivingThing entity : entities) { entity.beginTick(); grid.update(entity); }
            for (LivingThing entity : entities) { entity.prepareMovement(grid, STEP); }
            for (LivingThing entity : entities) { entity.update(STEP); }
            for (LivingThing entity : entities) { entity.applyMovement(terrain, STEP); }
            for (LivingThing entity : entities) { entity.resolveActions(grid,events,(steps+1)*STEP); }
            for (LivingThing entity : entities) {
                if (!entity.isAlive()) {
                    events.publish(new com.ecosphere.event.SimEvent(com.ecosphere.event.SimEvent.Type.DIED,
                            (steps+1)*STEP,entity.id(),entity.species(),entity.deathCause(),0));
                }
                if (entity.isAlive()) { grid.update(entity); } else { grid.remove(entity); }
            }
            entities.removeIf(entity -> !entity.isAlive());
            for (LivingThing parent : List.copyOf(entities)) {
                if (parent.canReproduce()) {
                    if (random.nextDouble()<parent.config().reproductionChance()) { parent.reproduce(); }
                    else { parent.deferReproduction(); }
                }
            }
            totalTickNanos += System.nanoTime() - start;
            measuredTicks++;
            steps++;
            accumulator = Math.max(0, accumulator - STEP);
            WorldClock.getInstance().setTime(steps * STEP);
            tracker.record(steps*STEP);
        }
    }

    public void setSpeed(double speed) {
        if (!Double.isFinite(speed) || speed <= 0 || speed > 64) { throw new IllegalArgumentException("Speed must be in (0,64]"); }
        this.speed = speed;
    }
    public void togglePause() { paused = !paused; }
    public boolean isPaused() { return paused; }
    public double speed() { return speed; }
    public long stepCount() { return steps; }
    public double time() { return steps * STEP; }
    public com.ecosphere.world.SpatialGrid spatialGrid() { return grid; }
    public double averageTickMillis() { return measuredTicks == 0 ? 0 : totalTickNanos / measuredTicks / 1_000_000; }
    public double interpolationAlpha() { return paused ? 1 : Math.clamp(accumulator / STEP, 0, 1); }
    public List<LivingThing> entities() { return readOnlyEntities; }
    public TerrainGenerator terrain() { return terrain; }
    public ChunkManager chunks() { return chunks; }
    public com.ecosphere.event.EventBus events() { return events; }
    public PopulationTracker populationTracker() { return tracker; }
    public Map<SpeciesType, Long> counts() {
        return tracker.counts();
    }
}
