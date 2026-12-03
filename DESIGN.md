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
| `view.EntityRenderer` | Appearance polymorphism through LivingThing | — |
| `ui.SimulationControls` | InputAdapter inheritance; simulation key encapsulation | — |
| `world.SpatialGrid` | Encapsulation of incremental spatial membership and local query work | Spatial Hash |
| `behavior.BehaviorStrategy` | Swappable decision abstraction | Strategy |
| `behavior.Steering` | Immutable validated direction and speed | Value Object |
| `behavior.Perception` | Encapsulation of nearby threats, prey, and peers | — |
| `behavior.WanderBehavior` | Encapsulated random heading, turn rate, and pause state | Strategy |
| `behavior.FleeBehavior` | Polymorphic nearest-threat steering | Strategy |
| `behavior.HuntBehavior` | Polymorphic nonlethal pursuit with contact stop | Strategy |
| `behavior.PriorityBehavior` | Composition of ordered applicable behaviors | Composite; Strategy |

Milestone 6 adds deterministic movement strategies, terrain-safe locomotion, and
a spatial hash, without eating or reproduction. Core uses only the Java standard library. Production classes above use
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
- Eating, reproduction, and additional panels remain for later milestones.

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
  Reproducible is a future-facing interface only: no reproduction or behaviors run.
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
- EntityRenderer draws size-scaled colored squares through ShapeRenderer, skipping
  dead entities and those outside the camera frustum. Entities draw after terrain,
  before minimap/UI. Debug text shows all species counts and current speed/pause.

| Species | Speed (tiles/s) | Max age (s) | Max energy | Drain/growth per second | Size (tiles) | RGB |
| --- | ---: | ---: | ---: | ---: | ---: | --- |
| Deer | 8 | 1800 | 120 | -0.04 | 1.8 | E8B780 |
| Rabbit | 11 | 900 | 60 | -0.025 | 0.9 | F4ECE1 |
| Wolf | 9 | 2200 | 150 | -0.05 | 1.7 | B7C7DC |
| Fox | 10 | 1500 | 90 | -0.035 | 1.2 | F77838 |
| Grass | stationary | 1200 | 30 | +0.12 | 0.65 | BDFF66 |
| Tree | stationary | 7200 | 250 | +0.06 | 3 | 153D26 |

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
- Herbivore config composes Flee > Wander; Predator config composes Hunt > Wander.
  The factory injects an independent seeded Random into each animal strategy.
  Simulation's factory uses its injected Random, so population and movement replay
  deterministically. Animal.setBehavior swaps strategies and clears pending steering.
  Direct species construction starts stationary until configured; plants ignore
  configuration and movement hooks and never acquire a strategy.
- Vision radii are Deer 36, Rabbit 28, Wolf 48, Fox 40 tiles. Wolf preyTypes is
  {Deer,Rabbit}; Fox preyTypes is {Rabbit}; other species have an empty prey set.
  Perception derives threats from others' preyTypes, prey from self.preyTypes, and
  peers from SpeciesType. Lists are nearest-first with ID tie breaks, exclude self,
  and include only live neighbors within the querying animal's radius.
- Wander has a seeded initial heading, a slowly varying turn rate bounded to
  0.7 radians/second, 0.5–2.5-second decision intervals, occasional pauses, and
  speed factor 0.65. Flee uses nearest threat and factor 1.5, with a deterministic
  direction for coincident positions. Hunt uses nearest prey and factor at most
  1.15; it caps travel to stop at the combined half-size distance. It never kills,
  consumes energy from prey, or invokes reproduction.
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
- EntityRenderer interpolates previous/current tick positions using the accumulator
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
