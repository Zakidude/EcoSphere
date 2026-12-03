# EcoSphere Design

| Class | OOP concept | Pattern |
| --- | --- | --- |
| `gen.NoiseGenerator` | Abstraction of a scalar noise source | Strategy |
| `gen.SimplexNoise` | Encapsulation of seeded permutations; interface polymorphism | Strategy implementation |
| `gen.FractalNoise` | Composition and interface polymorphism | Decorator |
| `world.Biome` | Encapsulation of immutable display names and RGB metadata | Enum value set |
| `world.Tile` | Encapsulation and immutability; value equality | Value Object |
| `gen.BiomeMapper` | Abstraction of terrain classification | Strategy |
| `gen.WhittakerBiomeMapper` | Polymorphism with named classification thresholds | Strategy implementation |
| `gen.TerrainGenerator` | Composition of independent noise layers; dependency injection | Strategy composition |
| `world.Chunk` | Encapsulation and composition of immutable tiles | — |
| `desktop.TerrainPreview` | Encapsulation of PNG export outside core | — |
| `world.ChunkManager` | Encapsulation of bounded chunk ownership, generation scheduling, and callbacks | LRU Cache; Observer |
| `view.ChunkTextureCache` | Encapsulation of GPU resources; composition with chunk ownership | Cache; Observer |
| `view.MapRenderer` | Composition of streaming, camera culling, and texture drawing | — |
| `view.CameraController` | InputAdapter inheritance; encapsulation of pan, zoom, and bounds | — |
| `ui.DebugOverlay` | Encapsulation of screen-space text and GPU resource ownership | — |
| `desktop.EcoSphereApplication` | Lifecycle polymorphism and module composition | — |
| `desktop.DesktopLauncher` | Encapsulation of LWJGL3 startup configuration | — |
| `world.MinimapProjection` | Encapsulation of pure coordinate conversion and edge clamping | — |
| `view.CameraSettings` | Encapsulation of immutable acceleration, damping, and zoom tuning | Value Object |
| `view.Minimap` | Encapsulation of background terrain sampling, GPU ownership, and captured input | — |
| `entity.LivingThing` | Encapsulated identity, energy, lifespan, position; abstract lifecycle hook | Template Method |
| `entity.Movable` | Movement abstraction | — |
| `entity.Reproducible` | Future reproduction contract abstraction | — |
| `entity.Edible` | Edible energy abstraction | — |
| `entity.DietType` | Type-safe diet abstraction | — |
| `entity.Animal` | Inherited metabolism; Movable polymorphism | Template Method specialization |
| `entity.Herbivore` | Animal specialization with plant diet | — |
| `entity.Predator` | Animal specialization with animal diet | — |
| `entity.Plant` | Inherited lifecycle; stationary Edible implementation | Template Method specialization |
| `species.SpeciesType` | Closed species identifier set | Factory discriminator |
| `species.Deer` | Herbivore inheritance; constructor-configured stats | — |
| `species.Rabbit` | Herbivore inheritance; constructor-configured stats | — |
| `species.Wolf` | Predator inheritance; constructor-configured stats | — |
| `species.Fox` | Predator inheritance; constructor-configured stats | — |
| `species.Grass` | Plant inheritance; growth and habitat configuration | — |
| `species.Tree` | Plant inheritance; growth and habitat configuration | — |
| `sim.EntityFactory` | Encapsulated construction and world-local identity allocation | Factory |
| `sim.Simulation` | Composition and injected Random; polymorphic entity updates | Fixed timestep accumulator |
| `sim.WorldClock` | Encapsulated active-world time | Singleton |
| `view.AnimatedEntityRenderer` | Composition of sprite animation, depth, LOD and presentation state | Observer composition |
| `ui.SimulationControls` | InputAdapter inheritance; simulation key encapsulation | — |
| `world.SpatialGrid` | Encapsulation of incremental spatial membership and local query work | Spatial Hash |
| `behavior.BehaviorStrategy` | Swappable decision abstraction | Strategy |
| `behavior.Steering` | Immutable validated direction and speed | Value Object |
| `behavior.Perception` | Encapsulation of nearby threats, prey, and peers | — |
| `behavior.WanderBehavior` | Encapsulated random heading, turn rate, and pause state | Strategy |
| `behavior.FleeBehavior` | Polymorphic nearest-threat steering | Strategy |
| `behavior.HuntBehavior` | Polymorphic nonlethal pursuit with contact stop | Strategy |
| `behavior.PriorityBehavior` | Composition of ordered applicable behaviors | Composite; Strategy |
| `entity.AnimalState` | Guarded animal lifecycle and timed action transitions | Enum-based State |
| `entity.DeathCause` | Immutable cause vocabulary with first-cause retention | — |
| `species.SpeciesConfig` | Immutable centralized species stats and lifecycle balance rules | Configuration Value Object |
| `behavior.SeekFoodBehavior` | Hunger-gated plant seeking through the strategy interface | Strategy |
| `event.SimEvent` | Immutable birth, death, and feeding notification | Observer event |
| `event.SimEvent.Type` | Closed event type vocabulary | — |
| `event.EventBus` | Encapsulation of ordered subscription and notification | Observer |
| `sim.PopulationTracker` | Event listener maintaining counts and immutable timed history | Observer |
| `sim.PopulationTracker.Sample` | Immutable population history snapshot | Value Object |
| `view.AnimationDefinition` | Immutable view-only state-to-animation definitions | Value Object |
| `view.SpriteSheetLoader` | Encapsulation of atlas lookup, partial fallback and GPU ownership | Resource owner |
| `view.PlaceholderSprites` | Encapsulation of procedural species art and a shared texture page | — |
| `view.PlaceholderSprites.Icon` | Closed presentation icon vocabulary | — |
| `view.EntityAnimationModel` | Encapsulation of facing, animation clocks and death snapshots without simulation mutation | Observer |
| `view.EntityAnimationModel.Frame` | Immutable draw snapshot for living entities and corpses | Value Object |
| `view.EntityAnimationModel.Track` | Private per-entity animation/facing memory | — |
| `view.EntityAnimationModel.Corpse` | Private frozen death pose and view-time lifetime | — |

Milestone 7.5 adds animated creature rendering and presentation effects on top of
the existing population cycle. No core files, simulation rules, or biological settings
change in this milestone. Core uses only the Java standard library. Production classes above use
the `com.ecosphere` prefix. Application lifecycle wiring moved from view to desktop
so view never needs a dependency on UI.

## Chunk streaming and rendering

- `ChunkManager` accepts a `TerrainGenerator` and a positive cache capacity (default
  512). Access refreshes LRU order. Eviction callbacks notify resource owners on the
  calling thread; core has no graphics dependency.
- `chunksInRect` uses half-open tile bounds `[minX,maxX)`, `[minY,maxY)` and generates
  a row-major immutable snapshot synchronously. Floor division handles negative
  coordinates. Empty rectangles return no chunks; reversed bounds are rejected.
- The interactive path uses `requestChunksInRect` and `generatePending(2)` instead.
  Each frame replaces stale requests with missing visible chunks, refreshes visible
  cache hits, and creates at most two new chunks. Missing terrain remains the dark
  green clear color briefly while the queue drains; there is no bulk generation in
  the render loop or background mutation.
- `ChunkTextureCache` uploads a 32x32 texture once per resident chunk. Biome RGB
  values become nearest-filtered pixels, flipped vertically to match world Y-up.
  Eviction disposes the matching texture immediately. Shutdown removes the listener
  and disposes all remaining textures, SpriteBatches, and UI resources.
- `MapRenderer` requests only the clamped camera rectangle, checks the frustum,
  and draws only resident visible chunks. Debug text distinguishes the visible
  target count from currently drawn chunks while loading.
- The world occupies `[0,4096)` on both axes. Seed 42 starts at tile `(2048,2048)`.
  WASD/arrows accelerate toward 120 tiles/second times zoom (diagonals normalized);
  wheel zoom eases exponentially, normally 0.25..2.0. The viewport is 180 tiles high at zoom 1 and
  preserves window aspect ratio. Camera bounds include the entire visible rectangle.
  On extreme window aspect ratios zoom is further capped so visible chunks fit the
  LRU and the viewport fits the world, avoiding cache thrashing or exposed borders.
- Additional panels and population graphs remain for later milestones.

## Smooth camera and minimap

- `CameraSettings` defaults to acceleration 1440 tiles/s², damping 12/s, and zoom
  easing speed 12/s. Pan integrates `dv/dt = acceleration * input * zoom - damping * v`
  analytically, including displacement, so constant input behaves consistently at
  different frame rates. Releasing keys decelerates naturally; clamped axes clear velocity.
- Wheel events adjust a clamped target zoom by a factor of 1.15 per notch. Actual
  zoom approaches that target using `exp(-zoomSpeed * dt)`. Each easing step adjusts
  camera position around the cursor captured at the last wheel event. The world
  point remains fixed beneath that cursor unless world bounds require clamping.
- Middle/right drag translates screen deltas into world distances and clears inertia.
  Minimap navigation resets velocity and pending zoom to avoid drift after relocation.
- The bordered minimap is 200x200 logical pixels at bottom-right (shrinks for tiny
  windows). One daemon worker samples seed-matched terrain every 16 tiles into a
  256x256 RGB image. Worker code touches no libGDX resources or chunk cache. Render
  polling uploads one texture on the GL thread when complete; until then it shows
  `Generating...`. Generation failures show `Unavailable`. Shutdown cancels work,
  interrupts sampling, and disposes all minimap resources on the render thread.
- `MinimapProjection` maps continuous world edges 0..4096 to minimap edges 0..size,
  clamps out-of-range coordinates, and uses Y-up coordinates. Minimap input converts
  screen Y-down coordinates before using the pure projection. A contrasting outline
  shows the current viewport. Clicking or dragging recenters the bounded camera.
- `InputMultiplexer(minimap, controls)` gives the minimap first refusal. Gestures
  beginning inside it stay captured even when dragged outside; gestures beginning
  in the world continue to the camera. Scroll over the minimap is consumed. M toggles
  visibility; a hidden minimap passes pointer input through. Debug help lists all controls.

## Terrain conventions

- Chunk-local coordinates are 0..31; world coordinates are `cx * 32 + x`, `cy * 32 + y`.
  Negative chunk coordinates work identically. Coordinates outside the integer world
  range fail explicitly instead of wrapping.
- Noise permutations are shuffled once using an injected `Random`; sampling consumes
  no random state. Elevation, moisture, and temperature use distinct seed offsets.
- Fractal noise uses normalized positive octave weights. Octaves are 1..32,
  persistence 0..1, lacunarity at least 1, and frequency positive and finite.
- Elevation is `clamp(0.5 + 0.675 * elevationNoise)`. Moisture is
  `clamp(0.5 + 0.5 * moistureNoise)`. Temperature is
  `clamp(0.6 + 0.5 * temperatureNoise - 0.35 * elevation)`.
- Classification is ordered: elevation <0.35 ocean; <0.38 beach; >0.84 mountain;
  >0.67 and temperature <0.23 snow. Remaining land: temperature <0.23 tundra;
  temperature >=0.46 and moisture <0.50 desert; temperature <0.46 and moisture
  >=0.45 forest; otherwise grassland. All thresholds live in named constants.
- Tuning changes only classification thresholds; noise layers, frequencies, and
  normalized terrain values remain unchanged. The lower snow elevation preserves
  snowy uplands while the lower cold cutoff reduces lowland tundra. The hot and
  dry cutoffs increase desert coverage; the wet cutoff balances forest coverage.
- Coverage is measured at seeds 42, 7, and 1234 across x=0..1999 and y=0..1999.

### Verified coverage (4,000,000 tiles per seed)

| Biome | Target | Seed 42 | Seed 7 | Seed 1234 |
| --- | ---: | ---: | ---: | ---: |
| Ocean | 18–28% | 22.5758% | 24.8445% | 23.6970% |
| Beach | 3–6% | 4.7216% | 4.5580% | 4.9000% |
| Grassland | 20–28% | 24.4665% | 23.3969% | 23.7090% |
| Forest | 14–22% | 19.6828% | 21.1103% | 19.0784% |
| Desert | 8–14% | 10.7646% | 10.6107% | 13.8087% |
| Tundra | 6–12% | 9.4631% | 6.8189% | 7.2492% |
| Snow | 3–6% | 4.7892% | 4.8798% | 4.5546% |
| Mountain | 3–6% | 3.5365% | 3.7810% | 3.0032% |

The parameterized coverage test enforces the exact targets for seed 42. For
seeds 7 and 1234 it expands each lower/upper bound by four percentage points
(clamped to 0–100%) and separately requires every biome to appear. All three
currently also satisfy the tighter targets. Percentages are rounded independently.
The coverage test prints fresh counts in
`core/build/test-results/test/TEST-com.ecosphere.gen.TerrainGeneratorTest.xml`.

Regenerated 1024x1024 previews are saved as `build/terrain-preview-42.png`,
`build/terrain-preview-7.png`, and `build/terrain-preview-1234.png`.
`build/terrain-preview.png` contains the default seed 42 preview.

## Test classes

| Class | OOP concept | Pattern |
| --- | --- | --- |
| `gen.SimplexNoiseTest` | Tests NoiseGenerator polymorphism and seeded encapsulation | — |
| `gen.FractalNoiseTest` | Tests composition with injected noise strategies | Decorator verification |
| `world.BiomeTest` | Tests encapsulated display metadata | — |
| `world.TileTest` | Tests immutable values and equality | Value Object verification |
| `gen.WhittakerBiomeMapperTest` | Tests BiomeMapper polymorphism and boundary precedence | Strategy verification |
| `gen.TerrainGeneratorTest` | Tests composition, determinism, cooling, and biome coverage | Strategy verification |
| `world.ChunkTest` | Tests encapsulated grid access and world coordinate mapping | — |
| `world.ChunkManagerTest` | Tests cache identity, eviction, regeneration, rectangles, observers, and generation budgets | LRU Cache; Observer verification |
| `view.CameraControllerTest` | Tests input encapsulation, zoom-scaled pan, world bounds, and viewport cache limits without a GL context | — |
| `view.ChunkTextureCacheTest` | Tests pixel orientation, nearest filtering, upload reuse, and disposal using recorded GL calls | Cache; Observer verification |
| `world.MinimapProjectionTest` | Tests pure conversion, round trips, edge clamping, and validation | — |

`view.CameraControllerTest` also covers frame-rate independence, acceleration and
damping, cursor-anchored zoom, middle/right dragging, settings validation, and
minimap gesture capture through the actual InputMultiplexer.

## Entity lifecycle and simulation (Milestone 5)

- `LivingThing.update(dt)` is a final template method with abstract `onUpdate(dt)`.
  This resolves the request for both a template and an abstract update: subclasses
  specialize the hook while aging, finite/nonnegative time validation, lifespan
  truncation, and old-age death remain enforced centrally. Dead entities cannot
  gain/lose energy, age, or move. Energy is clamped to 0..maxEnergy.
- Animals implement Movable, drain energy per simulated second, die immediately at
  zero energy, and expose hunger as a normalized energy deficit. Herbivore and
  Predator supply DietType polymorphically. Plants grow energy slowly from 30%
  capacity and implement Edible; eating kills them and removes their edible value.
  Reproducible is now implemented by LivingThing with maturity, energy, cooldown,
  and an injected offspring-creation callback (see Milestone 7).
- Each species configures its stats and immutable habitat set in its constructor.
  No type inspection selects update behavior. Only the factory switches SpeciesType
  to select a constructor. IDs are positive, monotonic, unique within a factory/world;
  independent simulations intentionally reuse ID sequences for deterministic replay.
  Direct constructors require caller-supplied unique IDs. Simulation rejects duplicate
  IDs on manual insertion.
- Animals now have autonomous movement configured through the factory, as described
  in Milestone 6 below. Plants remain stationary.
- Simulation owns the terrain/chunk references, injected Random, entity list, and
  factory. Its read-only entity view prevents callers from bypassing insertion guards.
  A 0.05-second accumulator calls the same update on each LivingThing and removes dead
  entities. Time is never dropped; speed scales newly supplied elapsed time. Pause
  preserves the fractional remainder. UI speed is bounded to 0.125..64; SPACE toggles
  pause and [ / ] halve/double speed. Camera input and rendering continue while paused.
- WorldClock is the singleton for one active world. Simulation initialization resets
  it; fixed steps publish `stepCount * 0.05` seconds. Each Simulation owns its own
  step count, so interleaved tests cannot alter its accumulated history. With multiple
  simulations the singleton reflects the most recently stepped world. A day is 120
  simulation seconds, with dayFraction in [0,1) and daylight in the first half.
- Initial population is exactly 400 grass, 60 trees, 40 rabbits, 25 deer, 6 wolves,
  and 8 foxes (539 total). Uniform rejection sampling uses a radius-300 disk centered
  at (2048,2048), the injected Random, and each species' habitat. Spawn checks use
  TerrainGenerator directly and never populate the render chunk LRU. Grass, trees,
  rabbits and deer use grassland/forest; wolves also permit tundra and foxes desert.
  There are bounded retries with an explicit error if suitable terrain is absent.
- AnimatedEntityRenderer replaces the previous ShapeRenderer entity path with
  SpriteBatch sprites, preserving interpolated positions and drawing after terrain,
  before minimap/UI. Details are in Milestone 7.5 below.

| Species | Speed (tiles/s) | Max age (s) | Max energy | Drain/growth per second | Size (tiles) | RGB |
| --- | ---: | ---: | ---: | ---: | ---: | --- |
| Deer | 8 | 1800 | 120 | -0.15 | 1.8 | E8B780 |
| Rabbit | 11 | 900 | 60 | -0.12 | 0.9 | F4ECE1 |
| Wolf | 9 | 2200 | 150 | -0.14 | 1.7 | B7C7DC |
| Fox | 10 | 1500 | 90 | -0.12 | 1.2 | F77838 |
| Grass | stationary | 1200 | 30 | +0.25 | 0.65 | BDFF66 |
| Tree | stationary | 7200 | 250 | +0.1 | 3 | 153D26 |

### Milestone 5 test classes

| Class | OOP concept | Pattern |
| --- | --- | --- |
| `entity.EntityHierarchyTest` | Tests all six concrete species, all abstract ancestors, energy/age guards, movement and Edible/Reproducible contracts | Template Method verification |
| `entity.EntityHierarchyTest.TestThing` | Concrete lifecycle and reproduction test fixture | Template Method specialization |
| `sim.EntityFactoryTest` | Tests each SpeciesType mapping, stats and unique IDs | Factory verification |
| `sim.WorldClockTest` | Tests identity and day/night wrapping | Singleton verification |
| `sim.SimulationTest` | Tests injected Random, habitats, exact counts, determinism, speed/pause, removal, and fixed steps | Accumulator verification |
| `sim.SimulationTest.CountingThing` | Polymorphic update counting fixture | Template Method specialization |
| `ui.SimulationControlsTest` | Tests key routing, speed limits and pause | — |

## Movement and spatial grid (Milestone 6)

- SpatialGrid uses configurable cells (default 16 tiles), mixed packed cell keys,
  insertion-ordered buckets, and a membership map. Insert is idempotent; update
  moves membership only when the cell changes. Remove deletes empty buckets.
  Queries enumerate intersecting cells, filter by exact circular distance, ignore
  dead entities, and return immutable ID-ordered results. `lastQueryCandidateCount`
  reports distance checks: the locality test finds one nearby entity among 10,000
  while examining exactly one candidate. Coordinate keys use a bijective 64-bit
  mix to avoid Long's x-XOR-y hash collisions on regular cell layouts.
- BehaviorStrategy returns nullable Steering: null declines a priority; an explicit
  zero vector claims it and stops movement. Steering is immutable, finite, direction
  length at most one, with speedFactor in 0..2. PriorityBehavior uses the first
  applicable strategy, including a stop, without type inspection.
- Herbivore config now composes Flee > hungry SeekFood > Wander; Predator config
  composes hungry Hunt > Wander.
  The factory injects an independent seeded Random into each animal strategy.
  Simulation's factory uses its injected Random, so population and movement replay
  deterministically. Animal.setBehavior swaps strategies and clears pending steering.
  Direct species construction starts stationary until configured; plants ignore
  configuration and movement hooks and never acquire a strategy.
- Vision radii are Deer 36, Rabbit 28, Wolf 48, Fox 40 tiles. Wolf preyTypes is
  {Deer,Rabbit}; Fox preyTypes is {Rabbit}; herbivore preyTypes is {Grass}; plants
  have an empty prey set.
  Perception derives threats from others' preyTypes, prey from self.preyTypes, and
  peers from SpeciesType. Lists are nearest-first with ID tie breaks, exclude self,
  and include only live neighbors within the querying animal's radius.
- Wander has a seeded initial heading, a slowly varying turn rate bounded to
  0.7 radians/second, 0.5–2.5-second decision intervals, occasional pauses, and
  speed factor 0.65. Flee uses nearest threat and factor 1.5, with a deterministic
  direction for coincident positions. Hunt uses nearest prey and factor at most
  1.15; it caps travel to stop at the combined half-size distance. It never kills,
  consumes energy from prey, or invokes reproduction within the strategy itself.
  Milestone 7 resolves feeding/catching and reproduction in separate action phases.
- Each tick snapshots previous positions and refreshes grid membership (also handling
  explicit external relocation), computes all steering against the unchanged tick
  state, runs lifecycle updates, applies movement, then updates/removes memberships.
  These are polymorphic LivingThing hooks; no instanceof dispatch or entity-wide
  perception scans are used. Plants inherit no-op movement hooks.
- Animal movement multiplies steering by speed and dt, clamps world coordinates to
  [0,4096), and checks terrain at substeps no longer than 0.25 tiles. If diagonal
  movement is blocked, it attempts each axis independently to slide. OCEAN and
  MOUNTAIN are forbidden for all land animals; other biome transitions are allowed.
  Natural blocked wandering turns as its heading changes, without teleportation.
- AnimatedEntityRenderer interpolates previous/current tick positions using the accumulator
  fraction (one tick of render latency), and culls at the interpolated location.
  Paused rendering uses current positions. Debug overlay adds only total entity
  count and average tick duration. Timing includes grid synchronization, perception,
  strategies, lifecycle, movement, and cleanup; it does not affect simulation state.
  The optional vision-circle UI toggle was not added.

### Verification and performance

- Two independent seed-42 populations remain position-identical after each of 1000
  ticks. Every animal is checked every tick for world bounds and forbidden biomes;
  plants retain their initial coordinates. The render chunk cache stays unloaded.
- A benchmark runs 5000 active animals (1250 each Rabbit, Deer, Wolf, Fox) across a
  1024x1024 region on uniform grassland. This measures full grid/strategy/movement
  ticks, excluding setup and rendering: 30 warmup ticks, then 100 measured ticks.
  Measured average on this machine: **39.868 ms/tick**, below the asserted **50 ms**
  budget for 20 Hz. This is a local timing regression check, not a hardware-independent
  guarantee; procedural terrain costs and different crowd densities can change it.

| Test class | OOP concept | Pattern |
| --- | --- | --- |
| `world.SpatialGridTest` | Tests membership, cell crossing, negative coordinates, removal and candidate locality | Spatial Hash verification |
| `behavior.MovementBehaviorTest` | Tests all steering strategies, perception, priority stops, seeded wander, runtime swap, sliding, and interpolation | Strategy; Composite verification |
| `sim.MovementSimulationTest` | Tests seeded replay, 1000-tick terrain safety, plant immobility, and 5000-animal timing | Spatial Hash; Strategy verification |

## Population cycle (Milestone 7)

- SpeciesConfig is the source of species appearance, speed, age, drain/growth,
  habitats, vision and diet, maturity, birth thresholds/costs/cooldowns/chance,
  nearby spawn/density limits, hard caps, hunger thresholds, catch odds, failed-hunt
  cost, juvenile scaling, interaction durations, and wander/flee/hunt tuning. Concrete
  species only select a config through inheritance; there are no stats type checks.
  Tree overrides a protected plant-food hook, so it cannot be eaten or targeted.
- AnimalState is an **enum-based State pattern**, not a hierarchy of State objects.
  Animal privately owns the state and action timer. Strategies select guarded
  WANDERING/FLEEING/HUNTING/RESTING states; actions own timed EATING and failed-hunt
  RESTING. DEAD is derived from death and cannot be assigned while alive. Timed actions
  reject behavior-state overrides and stop movement. getState() exposes state for a
  future animator. Herbivore food-seeking uses HUNTING as the existing seek/chase state.
- Hungry means energy <80% of current capacity. Herbivores flee threats before seeking
  the nearest Grass. Predators hunt their configured prey only when hungry. After
  movement, range and target liveness are rechecked. Edible is accessed polymorphically;
  one successful bite transfers the target's edible energy, kills it with EATEN,
  publishes ATE, and starts a 1.5-second eating interval. Grass yields its grown energy;
  prey yields 60% of its current capacity. Trees provide no edible value.
- Catch chance is Wolf 0.55 / Fox 0.45, using a per-animal seeded Random. Failure costs
  two energy and causes two seconds of RESTING. Multiple hunters cannot consume the
  same prey: each action rechecks alive. Failed catches do not harm the target.
- DeathCause is set once: OLD_AGE, STARVATION, or EATEN. All death paths preserve the
  first cause; die() defaults to OLD_AGE for explicit/manual legacy calls. Dead entities
  cannot be revived. Simulation publishes one DIED event when removing each entity.
- Reproducible.reproduce() requires a living, mature parent, sufficient energy, an
  expired cooldown, and an injected offspring callback. Simulation bounds birth
  attempts by habitat, world coordinates, same-species local density, and hard cap.
  A successful offspring is initialized as a baby before BORN is published; only
  successful births charge energy. Failed chance/location/cap attempts also start
  a cooldown, preventing per-tick retries against a full area. Each eligible attempt
  uses a seeded chance (animals 20%, grass 45%, tree 12%).
- Offspring start at age zero with 50% size/speed/vision/capacity and energy at 55%
  of that reduced capacity. These stats grow linearly to adult values by maturity;
  drain scales with growth. Initial population members are adult-sized at age zero,
  so they still must reach maturity age before reproducing. Offspring spawn within
  four tiles for animals, twelve for grass, and twenty for trees. No mate requirement
  or genetics is added in this milestone.
- Grass grows energy and spreads from surviving plants. Eaten individuals stay dead;
  nearby births repopulate their area. Grass has a local cap of 20 within 20 tiles;
  trees have a cap of five within 30 tiles and rare seed drops. Animal density cap
  is 12 within 16 tiles. Hard caps apply to manual insertions and births alike.
- Tick ordering: snapshot/grid refresh, decisions, lifecycle/metabolism, movement,
  feeding, death events/removal, births from a snapshot of surviving parents, then
  clock/history. Newborns first update on the next tick. Event times use the current
  step endpoint. Factory IDs reserve past manually inserted IDs and never reuse them.
- EventBus delivers ordered synchronous notifications using a listener snapshot.
  SimEvent contains type, simulation time, actor ID/species, death cause when DIED,
  and target ID when ATE. Initial population insertion publishes BORN too: overlay
  births include the initial 539. PopulationTracker subscribes first, maintains
  current counts, cumulative births/meals/deaths by cause, and immutable samples
  every ten simulation seconds, including time zero. It is ready for a later graph;
  this milestone changes only overlay counters, not controls, panels, or rendering.

| Species | Maturity (s) | Birth energy fraction | Cost | Cooldown (s) | Chance per eligible attempt | Hard cap |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Deer | 60 | 0.75 | 25 | 150 | 0.20 | 2000 |
| Rabbit | 30 | 0.75 | 12 | 100 | 0.20 | 2000 |
| Wolf | 90 | 0.75 | 35 | 240 | 0.20 | 1500 |
| Fox | 60 | 0.75 | 18 | 200 | 0.20 | 1500 |
| Grass | 20 | 0.45 | 2 | 15 | 0.45 | 1400 |
| Tree | 120 | 0.40 | 10 | 240 | 0.12 | 120 |

### Seed 42: ten simulated minutes, default start and speed

All six species were checked for extinction on every death event, not just minute
boundaries. Population caps were checked at each sample. No species went extinct.
The first high-fertility trial depleted grass; the settings above lower animal
reproductive frequency and preserve the food supply without forced spawning.

| Minute | Deer | Rabbit | Wolf | Fox | Grass | Tree |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 0 | 25 | 40 | 6 | 8 | 400 | 60 |
| 1 | 25 | 43 | 6 | 8 | 1115 | 60 |
| 2 | 31 | 41 | 6 | 10 | 1399 | 60 |
| 3 | 33 | 44 | 6 | 10 | 1400 | 60 |
| 4 | 34 | 46 | 6 | 10 | 1399 | 60 |
| 5 | 34 | 45 | 6 | 10 | 1400 | 68 |
| 6 | 35 | 47 | 6 | 10 | 1400 | 68 |
| 7 | 36 | 47 | 6 | 10 | 1400 | 68 |
| 8 | 36 | 46 | 6 | 11 | 1400 | 68 |
| 9 | 37 | 47 | 6 | 10 | 1399 | 76 |
| 10 | 37 | 48 | 8 | 10 | 1400 | 76 |

The headless table is printed in
`core/build/test-results/test/TEST-com.ecosphere.sim.PopulationCycleTest.xml`.
Same-seed 600-second event sequences and ten-second population histories match
exactly in a separate replay test. Existing 1000-tick movement safety and spatial
locality tests still pass. The 5000-animal benchmark remains below 50 ms/tick
(latest full-build measurement: 46.065 ms/tick on this machine).

| New test class | OOP concept | Pattern |
| --- | --- | --- |
| `entity.PopulationActionsTest` | Tests energy transfer, all relevant states/death causes, diet guards, maturity/cost/cooldown, juveniles, and seeded catches | State; Strategy verification |
| `event.EventBusTest` | Tests event records, ordered delivery/unsubscription, tracker counts, and immutable history snapshots | Observer verification |
| `species.SpeciesConfigTest` | Tests per-species invariants and immutable collections | Value Object verification |
| `sim.RegrowthTest` | Tests replacement spreading, habitat validation, density and hard caps | Factory; spatial query verification |
| `sim.PopulationCycleTest` | Tests ten-minute survival and minute counts, same-seed event and population-history replay | Observer; deterministic simulation verification |

## Animated presentation (Milestone 7.5)

- Core source, tests, and build files remain byte-for-byte unchanged. No getters were
  needed. The existing enum-based State pattern remains owned by Animal; view only
  reads getState(), isHungry(), isBaby(), size(), position interpolation and species.
  A single Animal presentation adapter reads animal-specific getters; simulation
  dispatch and decisions are untouched.
- AnimationDefinition maps WANDERING to walk (4 x 0.18 s), FLEEING/HUNTING to run
  (4 x 0.10 s), EATING to eat (3 x 0.20 s), RESTING to idle (2 x 0.45 s), DEAD to
  death (3 x 0.18 s). Death is non-looping and holds its final frame. Plants use
  simple generated idle sprites and death poses through the same SpriteBatch.
- SpriteSheetLoader checks internal `sprites/creatures.atlas`. Each species/motion
  group can independently override fallback frames, so partial artwork is valid.
  Actual atlas indices determine frame ordering/count. An optional integer `duration`
  region field on frame index 0 overrides frame duration in milliseconds. Other
  groups use procedural art. Supplied and fallback atlases are owned and disposed
  by the loader; shared atlas UVs are never flipped or mutated during rendering.
- PlaceholderSprites generates one 640x352 RGBA texture in memory, nearest-filtered.
  Deer have an elongated body and antlers; rabbits have round bodies and long ears;
  wolves have angular muzzles/tails; foxes have orange pointed bodies and bushy,
  pale-tipped tails. Grass blades and tree canopies remain simple sprites. Walk/run
  alternate legs and body bob; idle breathes; eating opens/closes a mouth; death
  compresses into a lying pose. Five generated head icons, a round dot and a soft
  radial-alpha oval shadow share that texture. No image files are required.
- EntityAnimationModel keeps animation clocks and last horizontal facing per ID.
  Direction comes from simulation tick displacement, not camera motion. State changes
  reset the animation clock, while stationary entities retain facing. Live animations
  follow simulation speed and freeze when paused. Baby size comes directly from the
  already-implemented core growth getter, without duplicating maturity rules in view.
- The model subscribes to DIED events before entities are removed. During notification
  it captures the source's current position/size and last facing into a view-side
  corpse, including entities never seen in a rendered frame. Corpses play the full
  species death animation, hold its final frame, then fade over two real-time seconds.
  They do not enter core lists, grids, food logic or population counts. Closing the
  renderer unsubscribes the listener and clears its presentation memory.
- The renderer culls at interpolated positions, sorts visible feet by descending Y
  (stable ID ties), then draws shadow/body/icons together. Lower entities therefore
  overlap higher entities. Movement has a small extra view-only bob. Left facing
  uses a negative SpriteBatch draw width, preserving shared atlas data.
- At camera zoom >=1.4, one tinted dot replaces each full sprite and its effects,
  reducing draw/texture work. Near-view icons fade continuously from full opacity
  at zoom <=0.55 to zero at >=1.1. HUNTING/FLEEING/EATING state icons can accompany
  hungry/baby icons. All icons disappear on corpses. T toggles both shadows and
  icons; it does not change simulation or atlas selection. Other controls are intact.

### Replacing placeholders with an atlas

Place `creatures.atlas` and its referenced PNG pages under
`view/src/main/resources/sprites/`, then launch normally. No Java edits are needed;
Gradle packages those resources. Runtime paths are classpath-relative `sprites/...`.
Use right-facing frames with consistent canvas/feet alignment, untrimmed and
unrotated, so the common ground pivot and mirrored drawing remain consistent.
TexturePacker can export this layout with rotation/whitespace stripping disabled.
Region names are lowercase `deer/walk`, `rabbit/run`, `wolf/eat`, `fox/idle`, etc.,
and `species/death`; repeated region names use numeric indices 0..N-1. FLEEING and
HUNTING both use `run`. Example region entries (following a standard page header):

```text
rabbit/walk
  bounds: 0,0,40,32
  index: 0
  duration: 180
rabbit/walk
  bounds: 40,0,40,32
  index: 1
```

Frame count comes from the atlas, and the first frame's optional duration overrides
uniform timing. Missing groups continue to use placeholders, making incremental
art replacement possible. The fallback utilities still supply shadows/icons/dots.

| New test class | OOP concept | Pattern |
| --- | --- | --- |
| `view.EntityAnimationModelTest` | Tests facing, interpolation, state changes, juveniles, unseen deaths, fade expiry and unsubscription | Observer; State presentation verification |
| `view.SpriteSheetLoaderTest` | Tests complete generated state coverage, distinct art/poses, indexed partial atlas overrides, metadata timing, actual atlas/page loading and disposal | Resource ownership verification |
