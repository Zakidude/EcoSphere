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
    private final PopulationTracker tracker;
    private final java.util.Set<Long> usedIds = new java.util.HashSet<>();
    private double eventTime;
    private double accumulator;
    private double speed = 1;
    private boolean paused;
    private long steps;
    private final WeatherSystem weather;
    private final Random disasterRandom;
    private final List<com.ecosphere.sim.disaster.Disaster> disasters = new ArrayList<>();
    private final Map<Long,com.ecosphere.world.Biome> weatherBiomes = new java.util.HashMap<>();
    private static final int WEATHER_BIOME_CACHE_SIZE = 65536;

    private boolean lodEnabled;
    private double focusX=2048,focusY=2048,lodRadius=600;
    private final java.util.List<LivingThing> scheduled=new ArrayList<>();
    public void configureLod(boolean enabled,double x,double y,double radius) {
        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(radius)||radius<=0)throw new IllegalArgumentException("Invalid LOD focus");
        if(commands!=null){commands.accept(s->s.configureLod(enabled,x,y,radius));return;}
        lodEnabled=enabled;focusX=x;focusY=y;lodRadius=radius;
    }
    public boolean lodEnabled() { return presentation!=null ? presentation.lodEnabled() : lodEnabled; }
    private double entityStep(LivingThing entity) { return lodEnabled && Math.hypot(entity.x()-focusX,entity.y()-focusY)>lodRadius ? STEP*4 : STEP; }
    private Simulation presentation;
    private java.util.function.Consumer<java.util.function.Consumer<Simulation>> commands;
    private long publicationNanos;
    private double publishedAverage,publishedMax;
    public void attachCommands(java.util.function.Consumer<java.util.function.Consumer<Simulation>> sink) { commands=sink; }
    public boolean isPresentation() { return commands!=null; }
    public void refreshPresentation(Simulation copy,java.util.List<com.ecosphere.event.SimEvent> notifications,long nanos,double average,double maximum) {
        for(var event:notifications)events.publish(event);
        presentation=copy;publicationNanos=nanos;publishedAverage=average;publishedMax=maximum;
    }
    public double snapshotAgeMillis() { return publicationNanos==0 ? 0 : (System.nanoTime()-publicationNanos)/1e6; }
    public double maximumTickMillis() { return publishedMax; }
    public LivingThing entityById(long id) { return entities().stream().filter(e->e.id()==id).findFirst().orElse(null); }
    public boolean requestSpawn(SpeciesType type,double x,double y) {
        if(commands==null)return spawn(type,x,y).isPresent();
        if(!canSpawn(type,x,y))return false;commands.accept(s->s.spawn(type,x,y));return true;
    }
    public Simulation(TerrainGenerator terrain, ChunkManager chunks, Random random) {
        this.terrain = Objects.requireNonNull(terrain);
        this.chunks = Objects.requireNonNull(chunks);
        this.random = Objects.requireNonNull(random);
        weather = new WeatherSystem(new Random(random.nextLong()));
        disasterRandom = new Random(random.nextLong());
        factory = new EntityFactory(random);
        tracker=new PopulationTracker(10);
        events.subscribe(tracker);
        WorldClock.getInstance().setTime(0);
    }

    public Simulation(long seed) { this(new TerrainGenerator(seed),new Random(seed)); }
    private Simulation(TerrainGenerator terrain,Random random) { this(terrain,new ChunkManager(terrain),random); }
    /** Reactivates this world after a failed replacement attempt without advancing it. */
    public void activateClock() { WorldClock.getInstance().setTime(time()); }
    public long seed() { return terrain.seed().orElseThrow(()->new IllegalStateException("Saving requires standard seed-generated terrain")); }
    /** Captures all causal state while keeping caches, callbacks and wall-clock profiling out of the Memento. */
    /** Immutable presentation transfer; placeholder RNG/strategies are never advanced or persisted by the UI. */
    public SaveData presentationSnapshot() {
        return new SaveData(SaveData.currentVersion(),"2026-01-01T00:00:00Z",seed(),steps,time(),time(),accumulator,speed,paused,eventTime,
            RandomState.initial(),RandomState.initial(),factory.nextId(),entities.stream().map(LivingThing::id).toList(),
            entities.stream().map(LivingThing::presentationSnapshot).toList(),weather.snapshot(),disasters.stream().map(com.ecosphere.sim.disaster.Disaster::snapshot).toList(),tracker.snapshot(),new SaveData.LodData(lodEnabled,focusX,focusY,lodRadius));
    }
    public SaveData snapshot(String savedAt) {
        return new SaveData(SaveData.currentVersion(),savedAt,seed(),steps,time(),time(),accumulator,speed,paused,eventTime,
                RandomState.capture(random),RandomState.capture(disasterRandom),factory.nextId(),
                usedIds.stream().sorted().toList(),entities.stream().map(LivingThing::snapshot).toList(),weather.snapshot(),
                disasters.stream().map(com.ecosphere.sim.disaster.Disaster::snapshot).toList(),tracker.snapshot(),new SaveData.LodData(lodEnabled,focusX,focusY,lodRadius));
    }
    /** Restores in isolation; the active clock is changed only after every entity and invariant validates. */
    public static Simulation restore(SaveData data) {
        Simulation simulation=new Simulation(data);WorldClock.getInstance().setTime(data.clockTime());return simulation;
    }
    private Simulation(SaveData data) {
        if(data.version()!=SaveData.currentVersion())throw new IllegalArgumentException("Unsupported save version: "+data.version());
        java.time.Instant.parse(data.savedAt());
        if(data.ticks()<0||!Double.isFinite(data.simTime())||data.simTime()!=data.ticks()*STEP||data.clockTime()!=data.simTime()
                ||!Double.isFinite(data.accumulator())||data.accumulator()<0||data.accumulator()>=STEP
                ||!Double.isFinite(data.eventTime())||data.eventTime()<0||data.eventTime()>data.simTime()
                ||data.weather().time()!=data.simTime())throw new IllegalArgumentException("Invalid simulation clock or accumulator");
        terrain=new TerrainGenerator(data.seed());chunks=new ChunkManager(terrain);
        random=RandomState.restore(data.randomState());disasterRandom=RandomState.restore(data.disasterRandomState());
        weather=WeatherSystem.restore(data.weather());factory=new EntityFactory(random);
        tracker=PopulationTracker.restore(data.population(),data.simTime());events.subscribe(tracker);
        for(long id:data.usedIds())if(id<=0||id>=data.nextEntityId()||!usedIds.add(id))throw new IllegalArgumentException("Invalid historical entity IDs");
        factory.restoreNextId(data.nextEntityId());
        Map<Long,LivingThing> byId=new java.util.HashMap<>();
        EnumMap<SpeciesType,Long> counts=new EnumMap<>(SpeciesType.class);
        for(var type:SpeciesType.values())counts.put(type,0L);
        for(var entityData:data.entities()) {
            LivingThing entity=EntityFactory.restoreIdentity(entityData);
            if(!usedIds.contains(entity.id())||byId.put(entity.id(),entity)!=null)throw new IllegalArgumentException("Duplicate or unallocated entity ID");
            counts.merge(entity.species(),1L,Long::sum);entities.add(entity);
        }
        if(!counts.equals(tracker.counts()))throw new IllegalArgumentException("Population counters do not match saved entities");
        for(var type:SpeciesType.values())if(counts.get(type)>com.ecosphere.species.SpeciesConfig.forType(type).hardCap())throw new IllegalArgumentException("Population exceeds species cap");
        for(int index=0;index<entities.size();index++) {
            LivingThing entity=entities.get(index);entity.restore(data.entities().get(index),byId);
            entity.configureReproduction(()->offspringNear(entity));grid.insert(entity);
        }
        for(var command:data.disasters())disasters.add(com.ecosphere.sim.disaster.TimedDisaster.restore(this,command));
        configureLod(data.lod().enabled(),data.lod().x(),data.lod().y(),data.lod().radius());
        steps=data.ticks();accumulator=data.accumulator();setSpeed(data.speed());paused=data.paused();eventTime=data.eventTime();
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
        entity.applyWeather(weatherAt(entity.x(),entity.y()));
        events.publish(new com.ecosphere.event.SimEvent(com.ecosphere.event.SimEvent.Type.BORN,
                eventTime,entity.id(),entity.species(),null,0));
    }

    /** Read-only spawn validation shared by the UI preview and the spawn command. */
    public boolean canSpawn(SpeciesType type, double x, double y) {
        if(presentation!=null)return presentation.canSpawn(type,x,y);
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
        if(commands!=null){long id=entity.id();commands.accept(s->{var e=s.entityById(id);if(e!=null)s.remove(e);});return true;}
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
        if(presentation!=null)return presentation.findNearest(x,y,radius);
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
        if(commands!=null)throw new IllegalStateException("Render snapshots cannot advance");
        if (!Double.isFinite(realSeconds) || realSeconds < 0 || !Double.isFinite(realSeconds * speed + accumulator)) {
            throw new IllegalArgumentException("Invalid elapsed time");
        }
        if (paused) { return; }
        tracker.record(steps*STEP);
        accumulator += realSeconds * speed;
        while (accumulator + 1e-12 >= STEP) {
            long start = System.nanoTime();
            eventTime=(steps+1)*STEP;
            WorldClock.getInstance().setTime(eventTime);
            weather.update(WorldClock.getInstance());
            for(var disaster:List.copyOf(disasters))disaster.update(STEP);
            disasters.removeIf(com.ecosphere.sim.disaster.Disaster::isFinished);
            for (LivingThing entity : entities) {
                entity.beginTick(); grid.update(entity);
                entity.applyWeather(weatherAt(entity.x(),entity.y()));
            }
            scheduled.clear();
            for(var entity:entities)if(!lodEnabled || entityStep(entity)==STEP || Math.floorMod(steps-entity.id(),4)==0)scheduled.add(entity);
            for (LivingThing entity : scheduled) { entity.prepareMovement(grid, entityStep(entity)); }
            for(var disaster:disasters)for(var entity:entities)disaster.steer(entity);
            for (LivingThing entity : scheduled) { entity.update(entityStep(entity)); }
            for (LivingThing entity : scheduled) { entity.applyMovement(terrain, entityStep(entity)); }
            for (LivingThing entity : scheduled) { entity.resolveActions(grid,events,(steps+1)*STEP); }
            collectDead();
            for(var entity:entities)grid.update(entity);
            for (LivingThing parent : List.copyOf(entities)) {
                if (parent.environmentAllowsReproduction() && parent.canReproduce()) {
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
        if(commands!=null){commands.accept(s->s.setSpeed(speed));return;}
        if (!Double.isFinite(speed) || speed <= 0 || speed > 64) { throw new IllegalArgumentException("Speed must be in (0,64]"); }
        this.speed = speed;
    }
    /** Disaster overrides take precedence over forced weather; newest applicable command wins. */
    public WeatherType weatherAt(double x,double y) {
        if(presentation!=null)return presentation.weatherAt(x,y);
        if(!Double.isFinite(x)||!Double.isFinite(y)||x<0||y<0||x>=4096||y>=4096)throw new IllegalArgumentException("Outside world");
        long key=((long)(int)Math.floor(x)<<32)|((int)Math.floor(y)&0xffffffffL);
        var biome=weatherBiomes.get(key);
        if(biome==null) {
            biome=terrain.tileAt((int)x,(int)y).biome();
            if(weatherBiomes.size()>=WEATHER_BIOME_CACHE_SIZE)weatherBiomes.clear();
            weatherBiomes.put(key,biome);
        }
        for(int i=disasters.size()-1;i>=0;i--) {
            var override=disasters.get(i).weatherOverride(biome);
            if(override.isPresent())return override.get();
        }
        return weather.at(x,y,biome);
    }
    /** Null restores the natural deterministic regional cycle; changing weather consumes no randomness. */
    public void forceWeather(WeatherType type) { if(commands!=null){commands.accept(s->s.forceWeather(type));return;} weather.force(type); }
    public java.util.Optional<WeatherType> forcedWeather() { if(presentation!=null)return presentation.forcedWeather(); return weather.forced(); }
    public List<com.ecosphere.sim.disaster.Disaster> activeDisasters() { if(presentation!=null)return presentation.activeDisasters(); return List.copyOf(disasters); }
    public double eventTime() { return eventTime; }
    public void triggerDisaster(com.ecosphere.sim.disaster.Disaster disaster) {
        if(commands!=null){commands.accept(s->s.triggerDisaster(disaster.copyFor(s)));return;}
        Objects.requireNonNull(disaster);
        if(disaster.simulation()!=this)throw new IllegalArgumentException("Disaster belongs to a different simulation");
        eventTime=time();disaster.start();
        if(!disaster.isFinished())disasters.add(disaster);
        collectDead();
    }
    /** Returns seeded sampling order without exposing the random generator or the owned entity list. */
    public List<LivingThing> randomizedDisasterTargets(SpeciesType type) {
        var targets=new ArrayList<>(entities.stream().filter(e->e.isAlive()&&e.species()==type).toList());
        Collections.shuffle(targets,disasterRandom);return List.copyOf(targets);
    }
    private void collectDead() {
        for(var entity:entities)if(!entity.isAlive()) {
            events.publish(new com.ecosphere.event.SimEvent(com.ecosphere.event.SimEvent.Type.DIED,
                    eventTime,entity.id(),entity.species(),entity.deathCause(),0));
            grid.remove(entity);
        }
        entities.removeIf(entity->!entity.isAlive());
    }
    public void togglePause() { if(commands!=null){commands.accept(Simulation::togglePause);return;} paused = !paused; }
    public boolean isPaused() { if(presentation!=null)return presentation.isPaused(); return paused; }
    public double speed() { if(presentation!=null)return presentation.speed(); return speed; }
    public long stepCount() { if(presentation!=null)return presentation.stepCount(); return steps; }
    public double time() { if(presentation!=null)return presentation.time(); return steps * STEP; }
    public com.ecosphere.world.SpatialGrid spatialGrid() { return grid; }
    public double averageTickMillis() { if(commands!=null)return publishedAverage; return measuredTicks == 0 ? 0 : totalTickNanos / measuredTicks / 1_000_000; }
    public double interpolationAlpha() { if(commands!=null)return isPaused()?1:Math.clamp(snapshotAgeMillis()/50,0,1); return paused ? 1 : Math.clamp(accumulator / STEP, 0, 1); }
    public List<LivingThing> entities() { if(presentation!=null)return presentation.entities(); return readOnlyEntities; }
    public TerrainGenerator terrain() { return terrain; }
    public ChunkManager chunks() { return chunks; }
    public com.ecosphere.event.EventBus events() { return events; }
    public PopulationTracker populationTracker() { if(presentation!=null)return presentation.populationTracker(); return tracker; }
    public Map<SpeciesType, Long> counts() {
        if(presentation!=null)return presentation.counts();
        return tracker.counts();
    }
}
