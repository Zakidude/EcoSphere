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
    private static boolean kernelReady,seededKernelReady;
    /** Prepares hot code in an isolated world before live fixed ticks; never uses the owner's RNG. */
    private static synchronized void prepareKernel() {
        if(kernelReady)return;double previousTime=WorldClock.getInstance().time();
        try {
            var flat=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->com.ecosphere.world.Biome.GRASSLAND);
            var scratch=new Simulation(flat,new ChunkManager(flat),new Random(0));var factory=new EntityFactory(new Random(0));
            var types=SpeciesType.values();
            for(int i=0;i<PopulationConfig.warmupEntities();i++) {
                var entity=factory.create(types[i%types.length],1900+i%40*6,1900+i/40*6);
                entity.initializePopulation(.1,.9,0);scratch.addEntity(entity);
            }
            for(int tick=0;tick<PopulationConfig.warmupTicks();tick++)scratch.advance(STEP);
            kernelReady=true;
        } finally {WorldClock.getInstance().setTime(previousTime);}
    }
    /** Primes seeded paths in an independent world sharing only pure terrain/cache data. */
    private static synchronized void prepareSeededKernel(Simulation initial) {
        if(seededKernelReady||initial.terrain.seed().isEmpty())return;
        double previousTime=WorldClock.getInstance().time();
        try {
            var scratch=new Simulation(initial.terrain,new ChunkManager(initial.terrain),new Random(0));
            new WorldPopulator(initial.terrain,scratch.random).populate(scratch);scratch.social.recruit(scratch.entities,scratch.grid);
            for(var entity:scratch.entities)entity.animal().ifPresent(animal->{animal.preparePerception(scratch.grid);scratch.water.prepareNear(animal.x(),animal.y(),animal.needs().waterSearchRadius());});
            scratch.water.prepareRemainder();scratch.water.warmNext(PopulationConfig.initialShorelineChunks());scratch.tracker.record(0);
            for(int tick=0;tick<PopulationConfig.seededWarmupTicks();tick++)scratch.advance(STEP);
            seededKernelReady=true;
        } finally {WorldClock.getInstance().setTime(previousTime);}
    }
    private final TerrainGenerator terrain;
    private final ChunkManager chunks;
    private final com.ecosphere.world.WaterLookup water;
    private CarcassSystem ecology=new CarcassSystem();
    private final SeasonSystem seasons=new SeasonSystem();
    public Season season(){return seasons.at(time());}
    public List<com.ecosphere.entity.Carcass> carcasses(){return presentation!=null?presentation.carcasses():ecology.bodies();}
    private SocialSystem social=new SocialSystem();
    public List<com.ecosphere.entity.Herd> herds() { return presentation!=null?presentation.herds():social.groups(); }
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

    private boolean lodEnabled;
    private double focusX=2048,focusY=2048,lodRadius=600;
    private final java.util.List<LivingThing> scheduled=new ArrayList<>();
    private double[] scheduledSteps=new double[1024];
    public void configureLod(boolean enabled,double x,double y,double radius) {
        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(radius)||radius<=0)throw new IllegalArgumentException("Invalid LOD focus");
        if(commands!=null){commands.accept(s->s.configureLod(enabled,x,y,radius));return;}
        lodEnabled=enabled;focusX=x;focusY=y;lodRadius=radius;
    }
    public boolean lodEnabled() { return presentation!=null ? presentation.lodEnabled() : lodEnabled; }
    private int period(LivingThing entity) {
        if(entity.updatePeriodTicks()>1)return entity.updatePeriodTicks();
        return lodEnabled && Math.hypot(entity.x()-focusX,entity.y()-focusY)>lodRadius ? 4 : 1;
    }
    private int animals,plants;
    private long maximumTickNanos;
    private boolean belowBudget(SpeciesType type) { return type.isAnimal()?animals<PopulationConfig.animalBudget():plants<PopulationConfig.plantBudget(); }
    private void countEntity(LivingThing entity,int delta) { if(entity.species().isAnimal())animals+=delta;else plants+=delta; }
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
    public double maximumTickMillis() { return commands!=null ? publishedMax : maximumTickNanos/1e6; }
    public LivingThing entityById(long id) { return entities().stream().filter(e->e.id()==id).findFirst().orElse(null); }
    public boolean requestSpawn(SpeciesType type,double x,double y) {
        if(commands==null)return spawn(type,x,y).isPresent();
        if(!canSpawn(type,x,y))return false;commands.accept(s->s.spawn(type,x,y));return true;
    }
    public Simulation(TerrainGenerator terrain, ChunkManager chunks, Random random) {
        this.terrain = Objects.requireNonNull(terrain);
        this.chunks = Objects.requireNonNull(chunks);
        water=new com.ecosphere.world.WaterLookup(terrain);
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
            RandomState.initial(),RandomState.initial(),factory.nextId(),usedIds.stream().sorted().toList(),
            entities.stream().map(LivingThing::presentationSnapshot).toList(),weather.snapshot(),disasters.stream().map(com.ecosphere.sim.disaster.Disaster::snapshot).toList(),tracker.snapshot(),new SaveData.LodData(lodEnabled,focusX,focusY,lodRadius),social.snapshot(),ecology.snapshot());
    }
    public SaveData snapshot(String savedAt) {
        return new SaveData(SaveData.currentVersion(),savedAt,seed(),steps,time(),time(),accumulator,speed,paused,eventTime,
                RandomState.capture(random),RandomState.capture(disasterRandom),factory.nextId(),
                usedIds.stream().sorted().toList(),entities.stream().map(LivingThing::snapshot).toList(),weather.snapshot(),
                disasters.stream().map(com.ecosphere.sim.disaster.Disaster::snapshot).toList(),tracker.snapshot(),new SaveData.LodData(lodEnabled,focusX,focusY,lodRadius),social.snapshot(),ecology.snapshot());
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
        terrain=new TerrainGenerator(data.seed());chunks=new ChunkManager(terrain);water=new com.ecosphere.world.WaterLookup(terrain);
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
        for(var type:SpeciesType.values())if(counts.get(type)>Math.max(com.ecosphere.species.SpeciesConfig.forType(type).hardCap(),com.ecosphere.species.SpeciesConfig.legacyRestoreCap(type)))throw new IllegalArgumentException("Population exceeds species cap");
        ecology=CarcassSystem.restore(data.ecology());
        for(int index=0;index<entities.size();index++) {
            LivingThing entity=entities.get(index);entity.restore(data.entities().get(index),byId,usedIds);
            entity.configureReproduction(()->offspringNear(entity));entity.configureTerrain(terrain);entity.configureWaterLookup(water);entity.animal().ifPresent(a->a.configureCarcasses(ecology));grid.insert(entity);countEntity(entity,1);
        }
        social=SocialSystem.restore(data.social(),byId);
        for(var command:data.disasters())disasters.add(com.ecosphere.sim.disaster.TimedDisaster.restore(this,command));
        var lod=data.lod()==null?new SaveData.LodData(false,2048,2048,600):data.lod();
        configureLod(lod.enabled(),lod.x(),lod.y(),lod.radius());
        steps=data.ticks();accumulator=data.accumulator();setSpeed(data.speed());paused=data.paused();eventTime=data.eventTime();
    }
    /** Seeds one initial population, sampling terrain directly without filling the chunk cache. */
    public void populate() {
        if (!entities.isEmpty() || steps != 0) { throw new IllegalStateException("Population already initialized"); }
        if(terrain.seed().isEmpty())prepareKernel();
        new WorldPopulator(terrain,random).populate(this);
        social.recruit(entities,grid);
        for(var entity:entities)entity.animal().ifPresent(animal->{animal.preparePerception(grid);water.prepareNear(animal.x(),animal.y(),animal.needs().waterSearchRadius());});
        water.prepareRemainder();water.warmNext(PopulationConfig.initialShorelineChunks());
        tracker.record(0);prepareSeededKernel(this);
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
        entities.add(entity);countEntity(entity,1);
        entity.configureTerrain(terrain);entity.configureWaterLookup(water);entity.animal().ifPresent(a->a.configureCarcasses(ecology));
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
        return belowBudget(type) && tracker.counts().get(type) < config.hardCap()
                && config.acceptsHabitat(terrain,x,y);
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
        grid.remove(entity);social.remove(entity);countEntity(entity,-1);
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
        if (!belowBudget(parent.species()) || tracker.counts().get(parent.species())>=c.hardCap()) { return null; }
        long neighbors=grid.queryRadius(parent.x(),parent.y(),c.densityRadius()).stream()
                .filter(e->e.species()==parent.species()).count();
        if (neighbors>=c.densityCap()) { return null; }
        for(int attempt=0;attempt<c.spawnAttempts();attempt++) {
            double angle=random.nextDouble()*Math.PI*2;
            double distance=random.nextDouble()*c.spawnRadius();
            double x=parent.x()+Math.cos(angle)*distance, y=parent.y()+Math.sin(angle)*distance;
            if(x<0 || y<0 || x>=4096 || y>=4096 || !c.acceptsHabitat(terrain,x,y)) { continue; }
            LivingThing child=factory.create(parent.species(),x,y);
            child.initializeBaby();parent.registerChild(child);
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
            water.warmNext(PopulationConfig.shorelineChunksPerTick());
            ecology.update(STEP,terrain,seasons.effects());
            for(var disaster:List.copyOf(disasters))disaster.update(STEP);
            disasters.removeIf(com.ecosphere.sim.disaster.Disaster::isFinished);
            for (LivingThing entity : entities) {
                entity.beginTick();if(entity.species().isAnimal())grid.update(entity);
                entity.applyWeather(weatherAt(entity.x(),entity.y()));
            }
            scheduled.clear();
            for(var entity:entities) {
                int interval=period(entity);
                if(Math.floorMod(steps-entity.id(),interval)==0) {
                    int index=scheduled.size();
                    if(index==scheduledSteps.length)scheduledSteps=java.util.Arrays.copyOf(scheduledSteps,index*2);
                    scheduledSteps[index]=STEP*interval;scheduled.add(entity);
                }
            }
            for(var entity:scheduled)entity.preparePerception(grid);
            social.update(entities,grid,steps);
            for(int index=0;index<scheduled.size();index++)scheduled.get(index).prepareMovement(grid,scheduledSteps[index]);
            for(var disaster:disasters)for(var entity:entities)disaster.steer(entity);
            for(int index=0;index<scheduled.size();index++) {
                var entity=scheduled.get(index);double dt=scheduledSteps[index];entity.update(dt);
                if(entity.nutrientGrowthRate()>0)entity.gainEnergy(entity.nutrientGrowthRate()*ecology.nutrientsAt(entity.x(),entity.y())*dt);
            }
            for(int index=0;index<scheduled.size();index++)scheduled.get(index).applyMovement(terrain,scheduledSteps[index]);
            for (LivingThing entity : scheduled) { entity.resolveActions(grid,events,(steps+1)*STEP); }
            collectDead();
            for(var entity:scheduled)if(entity.species().isAnimal())grid.update(entity);
            for (LivingThing parent : scheduled) {
                if (parent.environmentAllowsReproduction() && parent.canReproduce()) {
                    if (random.nextDouble()<Math.min(1,parent.config().reproductionChance()*seasons.effects().births()*parent.seedChanceMultiplier())) { parent.reproduce(); }
                    else { parent.deferReproduction(); }
                }
            }
            long duration=System.nanoTime()-start;totalTickNanos += duration;maximumTickNanos=Math.max(maximumTickNanos,duration);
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
        var biome=terrain.biomeAt((int)x,(int)y);
        for(int i=disasters.size()-1;i>=0;i--) {
            var override=disasters.get(i).weatherOverride(biome);
            if(override.isPresent())return override.get();
        }
        var regional=weather.at(x,y,biome);
        return season()==Season.WINTER && weather.forced().isEmpty() && regional==WeatherType.CLEAR && biome!=com.ecosphere.world.Biome.OCEAN && biome!=com.ecosphere.world.Biome.DESERT?WeatherType.SNOW:regional;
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
            grid.remove(entity);social.remove(entity);countEntity(entity,-1);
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
