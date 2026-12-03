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
    private final EntityFactory factory = new EntityFactory();
    private final List<LivingThing> entities = new ArrayList<>();
    private final List<LivingThing> readOnlyEntities = Collections.unmodifiableList(entities);
    private double accumulator;
    private double speed = 1;
    private boolean paused;
    private long steps;

    public Simulation(TerrainGenerator terrain, ChunkManager chunks, Random random) {
        this.terrain = Objects.requireNonNull(terrain);
        this.chunks = Objects.requireNonNull(chunks);
        this.random = Objects.requireNonNull(random);
        WorldClock.getInstance().setTime(0);
    }

    /** Seeds one initial population, sampling terrain directly without filling the chunk cache. */
    public void populate() {
        if (!entities.isEmpty() || steps != 0) { throw new IllegalStateException("Population already initialized"); }
        spawn(SpeciesType.GRASS, 400);
        spawn(SpeciesType.TREE, 60);
        spawn(SpeciesType.RABBIT, 40);
        spawn(SpeciesType.DEER, 25);
        spawn(SpeciesType.WOLF, 6);
        spawn(SpeciesType.FOX, 8);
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
                entities.add(factory.create(type, x, y));
                remaining--;
            }
        }
        if (remaining != 0) { throw new IllegalStateException("Insufficient suitable habitat for " + type); }
    }

    public void addEntity(LivingThing entity) {
        Objects.requireNonNull(entity);
        if (entities.stream().anyMatch(existing -> existing.id() == entity.id())) {
            throw new IllegalArgumentException("Duplicate entity ID");
        }
        entities.add(entity);
    }

    /** Advances all accumulated time; pause preserves the fractional remainder. */
    public void advance(double realSeconds) {
        if (!Double.isFinite(realSeconds) || realSeconds < 0 || !Double.isFinite(realSeconds * speed + accumulator)) {
            throw new IllegalArgumentException("Invalid elapsed time");
        }
        if (paused) { return; }
        accumulator += realSeconds * speed;
        while (accumulator + 1e-12 >= STEP) {
            for (LivingThing entity : entities) { entity.update(STEP); }
            entities.removeIf(entity -> !entity.isAlive());
            steps++;
            accumulator = Math.max(0, accumulator - STEP);
            WorldClock.getInstance().setTime(steps * STEP);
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
    public List<LivingThing> entities() { return readOnlyEntities; }
    public TerrainGenerator terrain() { return terrain; }
    public ChunkManager chunks() { return chunks; }
    public Map<SpeciesType, Long> counts() {
        EnumMap<SpeciesType, Long> counts = new EnumMap<>(SpeciesType.class);
        for (SpeciesType type : SpeciesType.values()) { counts.put(type, 0L); }
        for (LivingThing entity : entities) { counts.merge(entity.species(), 1L, Long::sum); }
        return Collections.unmodifiableMap(counts);
    }
}
