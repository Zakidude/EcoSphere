# EcoSphere Design

Current presentation: the pre-12B panels, camera and unscaled sprites have been
restored while retaining 12C–12F. The 12B section below is historical; see the final
"Pre-12B presentation restoration" section for the current layout and verification.

## Final presentation guide (Milestone 11)

This index describes the current implementation. The milestone notes below preserve
historical decisions and measurements; earlier statements about reserved features,
nearest-filtered terrain, synchronous updates or save version 1 describe earlier stages.
No simulation sources or rules changed in Milestone 11. No bug fixes were made.

Paths below are relative to this repository. Open the linked files during the demo.
Each entry names real source classes and their role; client examples are explicitly
identified rather than presented as additional pattern implementations.

| OOP concept | Source examples and one-line explanations |
| --- | --- |
| Abstraction | [LivingThing](core/src/main/java/com/ecosphere/entity/LivingThing.java): abstract lifecycle hides species details behind update hooks.<br>[Animal](core/src/main/java/com/ecosphere/entity/Animal.java): shared metabolism and movement leave diet/behavior specialization to subclasses.<br>[Plant](core/src/main/java/com/ecosphere/entity/Plant.java): stationary growth and edible contracts hide plant-specific configuration. |
| Inheritance | [Rabbit](core/src/main/java/com/ecosphere/species/Rabbit.java): inherits herbivore lifecycle and feeding behavior.<br>[Wolf](core/src/main/java/com/ecosphere/species/Wolf.java): inherits predator metabolism with its own constructor configuration.<br>[Grass](core/src/main/java/com/ecosphere/species/Grass.java): specializes Plant's weather-sensitivity hook. |
| Polymorphism | [Simulation](core/src/main/java/com/ecosphere/sim/Simulation.java): calls entity lifecycle/movement hooks through LivingThing references.<br>[PriorityBehavior](core/src/main/java/com/ecosphere/behavior/PriorityBehavior.java): invokes decide through BehaviorStrategy without switching on species.<br>[Wildfire](core/src/main/java/com/ecosphere/sim/disaster/Wildfire.java): invokes exposeToFire/fleeFrom so plants and animals respond differently. |
| Encapsulation | [LivingThing](core/src/main/java/com/ecosphere/entity/LivingThing.java): private energy/age/alive fields change through guarded lifecycle methods.<br>[SpatialGrid](core/src/main/java/com/ecosphere/world/SpatialGrid.java): private buckets and membership are accessed through query/update operations.<br>[SaveService](core/src/main/java/com/ecosphere/sim/SaveService.java): hides JSON validation and atomic file replacement behind checked operations. |
| Interfaces | [Animal](core/src/main/java/com/ecosphere/entity/Animal.java): implements Movable and Edible contracts.<br>[Plant](core/src/main/java/com/ecosphere/entity/Plant.java): implements Edible without implementing Movable.<br>[SimplexNoise](core/src/main/java/com/ecosphere/gen/SimplexNoise.java): implements NoiseGenerator independently of its consumers. |

| Pattern | Source examples and one-line explanations |
| --- | --- |
| Factory | [EntityFactory](core/src/main/java/com/ecosphere/sim/EntityFactory.java): centralizes species construction, behavior setup and IDs.<br>[Simulation](core/src/main/java/com/ecosphere/sim/Simulation.java): factory client validates habitat/caps before adding entities. |
| Strategy | [WanderBehavior](core/src/main/java/com/ecosphere/behavior/WanderBehavior.java): seeded wandering implements the decision contract.<br>[FleeBehavior](core/src/main/java/com/ecosphere/behavior/FleeBehavior.java): replaces wandering when a threat is perceived.<br>[HuntBehavior](core/src/main/java/com/ecosphere/behavior/HuntBehavior.java): supplies pursuit steering independently of animal inheritance. |
| Composite | [PriorityBehavior](core/src/main/java/com/ecosphere/behavior/PriorityBehavior.java): treats an ordered list of strategies as one strategy.<br>[Herbivore](core/src/main/java/com/ecosphere/entity/Herbivore.java): client composes Flee, SeekFood and Wander.<br>[Predator](core/src/main/java/com/ecosphere/entity/Predator.java): client composes Hunt and Wander. |
| Observer | [EventBus](core/src/main/java/com/ecosphere/event/EventBus.java): delivers domain events to subscribed consumers.<br>[PopulationTracker](core/src/main/java/com/ecosphere/sim/PopulationTracker.java): listener records counters and history.<br>[PopulationGraphModel](ui/src/main/java/com/ecosphere/ui/PopulationGraphModel.java): presentation listener invalidates cached graph data. |
| Singleton | [WorldClock](core/src/main/java/com/ecosphere/sim/WorldClock.java): one clock per calling thread through getInstance, isolating owner and presentation clocks.<br>[Simulation](core/src/main/java/com/ecosphere/sim/Simulation.java): clock client advances the owner's time.<br>[DayNightLighting](view/src/main/java/com/ecosphere/view/DayNightLighting.java): presentation consumer projects the clock fraction supplied by desktop. Only WorldClock implements this pattern. |
| Decorator | [FractalNoise](core/src/main/java/com/ecosphere/gen/FractalNoise.java): wraps any NoiseGenerator and layers octaves behind the same contract.<br>[ObstacleAvoidance](core/src/main/java/com/ecosphere/behavior/ObstacleAvoidance.java): wraps a SteeringProcessor to add terrain probes and recovery.<br>[Animal](core/src/main/java/com/ecosphere/entity/Animal.java): client sends every behavior's final result through the navigation decorator. |
| State | [Animal](core/src/main/java/com/ecosphere/entity/Animal.java): guards enum-based action states and timed transitions.<br>[WeatherType](core/src/main/java/com/ecosphere/sim/WeatherType.java): enum states supply immutable effect configurations.<br>[WeatherSystem](core/src/main/java/com/ecosphere/sim/WeatherSystem.java): selects regional states from seed and simulation time. This is enum-based State rather than one class per state. |
| Command | [Wildfire](core/src/main/java/com/ecosphere/sim/disaster/Wildfire.java): receiver-bound action with start/update/end lifecycle.<br>[Meteor](core/src/main/java/com/ecosphere/sim/disaster/Meteor.java): instant spatial-kill action through the same contract.<br>[SimulationRunner](core/src/main/java/com/ecosphere/sim/SimulationRunner.java): queues owner-thread consumers in FIFO order. |
| Memento | [SaveData](core/src/main/java/com/ecosphere/sim/SaveData.java): immutable causal snapshot with version and nested data.<br>[SaveService](core/src/main/java/com/ecosphere/sim/SaveService.java): caretaker validates and persists full snapshots.<br>[LivingThing](core/src/main/java/com/ecosphere/entity/LivingThing.java): originator captures/restores its private state. |
| Producer-Consumer | [SimulationRunner](core/src/main/java/com/ecosphere/sim/SimulationRunner.java): produces immutable publications through AtomicReference.<br>[EcoSphereApplication](desktop/src/main/java/com/ecosphere/desktop/EcoSphereApplication.java): consumes publications and acknowledges events on the render thread.<br>[Simulation](core/src/main/java/com/ecosphere/sim/Simulation.java): presentation proxy routes commands while exposing a separate render-owned copy. |

Additional patterns are documented in the class table: Template Method in LivingThing,
LRU caching in ChunkManager, and immutable value objects throughout the snapshot model.

### Demo and diagrams

- [Entity hierarchy](docs/uml-entities.md)
- [Behavior strategies](docs/uml-behaviors.md)
- [Simulation and events](docs/uml-simulation-events.md)
- [Threading and snapshots](docs/uml-threading.md)
- [Five-minute demonstration](docs/DEMO_SCRIPT.md)
- [Simple OOP presentation and source walkthrough](docs/TEAM_DEMO_GUIDE.md)
- [Twenty viewer questions](docs/QA.md)

Demo launch is `./gradlew :desktop:run --args="--demo"`. It starts seed 42 at
(2048,1984), 1x speed and graph visible. C toggles a 56-second looping camera tour;
press C again before manually selecting/following or navigating. The tour is purely
presentation code in [DemoTour](view/src/main/java/com/ecosphere/view/DemoTour.java),
with immutable DemoTour.Point waypoints. Its elapsed time is independent of simulation
time, so it continues while the simulation is paused. LOD defaults off; leave it off
when comparing deterministic runs, since camera input influences enabled LOD.

## Class catalog and milestone history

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
| `ui.GameUi` | Composition of Scene2D panels, input capture, and hotkey routing | — |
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
| `ui.GeneratedSkin` | Encapsulation of generated styles and resource ownership | — |
| `ui.WorldInteractionController` | Encapsulation of map selection, follow, and tool commands | Command routing |
| `ui.WorldInteractionController.Tool` | Closed map-tool mode vocabulary | — |
| `ui.InspectorPanel` | Read-only entity projection and follow controls | — |
| `ui.ControlPanel` | Composition of simulation controls and tool selection | — |
| `ui.StatsPanel` | Read-only population and clock projection | Observer data consumer |
| `ui.PopulationGraphModel` | Cached immutable history projection with event invalidation | Observer |
| `ui.PopulationGraphModel.Data` | Immutable bounded chart data | Value Object |
| `ui.PopulationGraph` | Scene2D composition of legend and custom chart geometry | Observer composition |
| `ui.PopulationGraph.Plot` | Encapsulation of line rendering within a Scene2D batch | — |
| `view.VisualSettings` | Encapsulation of quality, terrain, water, prop, shadow and lighting tunables | — |
| `view.VisualSettings.Quality` | Closed High/Low presentation modes | — |
| `view.TerrainPainter` | Encapsulation of CPU-only continuous terrain reconstruction and detail | Worker/render-thread separation |
| `view.TerrainPainter.Raster` | Exclusive completed pixel-data handoff to the GPU owner | — |
| `view.TerrainPainter.Node` | Private sampled palette and variation data | — |
| `view.DecorationGenerator` | Seeded view-only prop generation without simulation identities | — |
| `view.DecorationGenerator.Kind` | Closed biome decoration vocabulary | — |
| `view.DecorationGenerator.Decoration` | Immutable prop placement | Value Object |
| `view.DecorationLayer` | Composition of culling, generated prop sprites and sun shadows | — |
| `view.DayNightLighting` | Read-only projection of WorldClock phase into presentation lighting | — |
| `view.DayNightLighting.Light` | Immutable world, creature and sun parameters | Value Object |
| `view.ChunkTextureCache.Entry` | Encapsulation of resident texture and replacement worker lifetime | Observer resource ownership |
| `view.AnimatedEntityRenderer.DepthItem` | Shared depth-sorted creature/decoration drawing callback | Command |
| `sim.WeatherType` | Enum states supplying immutable environment behavior | State |
| `sim.WeatherEffects` | Centralized immutable growth, metabolism, movement, vision and disaster tuning | Configuration Value Object |
| `sim.WeatherSystem` | Encapsulation of seeded regional state and clock-driven transitions | Enum-based State |
| `sim.disaster.Disaster` | Abstract lifecycle and receiver-bound action contract | Command |
| `sim.disaster.Disaster.Kind` | Type-safe read-only disaster metadata | Enum value set |
| `sim.disaster.TimedDisaster` | Shared lifecycle, guarded execution and exactly-once events | Command; Template Method |
| `sim.disaster.Drought` | Polymorphic temporary regional weather override | Command |
| `sim.disaster.Blizzard` | Polymorphic temporary all-land cold override | Command |
| `sim.disaster.Wildfire` | Encapsulated spreading plant damage and hazard steering | Command |
| `sim.disaster.Plague` | Encapsulated exact seeded species casualty selection | Command |
| `sim.disaster.Meteor` | Encapsulated instant spatial area kill | Command |
| `view.WeatherVisualModel` | Read-only regional projection and view-time fading | Observer data consumer |
| `view.WeatherVisualModel.Fire` | Immutable fire draw snapshot | Value Object |
| `view.WeatherVisualModel.FireTrack` | Private fading-emitter memory independent of core lifetime | — |
| `view.WeatherRenderer` | Composition of generated art, bounded particles and interpolated overlays | Resource owner |

Milestone 9A adds smooth, detailed terrain, water effects, deterministic view props,
and day/night lighting. Core source, tests and build files are unchanged from the
start of Milestone 9A; no new getters are needed. Earlier UI API changes remain
as documented in Milestone 8. Core has no libGDX dependency; Milestone 10A adds Gson at the persistence boundary. Production classes above use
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
- `ChunkTextureCache` now paints terrain on a worker and uploads at most two ready
  textures per frame. High uses 128x128 interior pixels per chunk (4x4 per tile),
  Low uses 64x64, both with a one-pixel global-sample gutter and linear filtering.
  Eviction cancels pending work and disposes the texture. Shutdown removes the
  listener, interrupts the worker, and frees all remaining render resources.
- `MapRenderer` requests only the clamped camera rectangle, checks the frustum,
  and draws only resident visible chunks. Debug text distinguishes the visible
  target count from currently drawn chunks while loading.
- The world occupies `[0,4096)` on both axes. Seed 42 starts at tile `(2048,2048)`.
  WASD/arrows accelerate toward 120 tiles/second times zoom (diagonals normalized);
  wheel zoom eases exponentially, normally 0.25..2.0. The viewport is 180 tiles high at zoom 1 and
  preserves window aspect ratio. Camera bounds include the entire visible rectangle.
  On extreme window aspect ratios zoom is further capped so visible chunks fit the
  LRU and the viewport fits the world, avoiding cache thrashing or exposed borders.
- Inspector, controls, stats, help, and population graphs are implemented in Milestone 8.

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
- DeathCause is set once: OLD_AGE, STARVATION, EATEN, or (for the UI removal tool) REMOVED. All death paths preserve the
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

## Scene2D interface (Milestone 8)

- GeneratedSkin owns a one-pixel texture, libGDX's bundled default font, and simple
  panel/button/list/energy-bar styles. No external UI artwork or skin JSON is needed.
  GameUi owns Stage, Skin, panels, and graph resources; dispose unregisters the graph
  Observer and frees GPU resources. The old immediate DebugOverlay is replaced by
  Scene2D status and statistics; all existing simulation and rendering hotkeys remain.
- InputMultiplexer ordering is exactly `GameUi, Minimap, CameraController,
  WorldInteractionController`. GameUi routes unhandled keyboard shortcuts to existing
  SimulationControls and AnimatedEntityRenderer handlers, so SPACE, brackets and T
  still work. Its root is children-only: empty map space never becomes a UI hit.
  Visible panel backgrounds capture all mouse buttons and wheel events. Touch focus
  persists through dragging outside the panel, preventing camera/tool leakage. Modal
  help captures outside clicks too. Camera keyboard polling pauses while modal help
  or a focused Scene2D widget is active; follow and simulation remain live.
- The inspector and controls dock left; stats dock top-right; the graph occupies the
  lower center. The bottom-right 204x204 minimap footprint remains reserved even if
  M hides it. Windows have a 960x640 minimum client size, allowing full layout at both
  that size and the default 1280x720. No panel rectangle overlaps the minimap.
- Left-click Select queries Simulation.findNearest through SpatialGrid, within a
  small zoom-scaled radius. The selected entity gets a ground highlight drawn before
  its sprite. InspectorPanel updates species/ID, animal state (plants: GROWING),
  age/max age, energy text/bar, hunger, position, biome, and baby status live. Parent
  and offspring lineage is not recorded by core, so the panel explicitly says not
  tracked rather than inventing it. Esc or empty-ground selection clears selection
  and follow; death/removal clears it automatically.
- F or the Follow button locks the camera to the selected interpolated position.
  CameraController.follow preserves the pending smooth zoom target and applies world
  clamping, unlike the minimap's immediate moveTo. Selecting a new entity transfers
  follow; switching to a map-edit tool turns it off. No entity or biological state is
  changed by inspection/follow.
- ControlPanel (TAB) provides pause/play, 0.5x/1x/2x/4x/8x speed buttons, a species
  selector, and Select/Spawn/Remove modes. Select is default. Choosing a species
  activates Spawn; clicking valid habitat creates an adult-sized age-zero entity.
  The map cursor is green for a valid placement and red for invalid habitat, world
  edges, or the hard cap. UI/minimap areas suppress that cursor. Remove uses the
  same nearby lookup, updates counters/grid immediately (also while paused), and
  records REMOVED rather than mislabeling the death as aging or starvation.
- Simulation.canSpawn is a read-only preflight shared by preview and spawn.
  Simulation.spawn(type,x,y) returns Optional.empty for invalid coordinates/habitat
  or a full species cap; failed attempts consume neither IDs nor seeded randomness.
  Successful spawns use the existing factory, insertion, reproduction binding,
  spatial membership, and BORN notifications. Simulation.findNearest queries only
  local spatial buckets and resolves distance ties by ID. Simulation.remove returns
  false for absent/already-removed entities, publishes one DIED event before removing
  the source, preserves an existing death cause if already dead, and removes spatial
  membership immediately. View-side corpses therefore continue to work unchanged.
  Read-only Simulation.time and WorldClock.dayCount support display without duplicating
  clock constants. Natural tick behavior and default population balance are unchanged.
- PopulationGraphModel is an Observer of simulation events. It invalidates cached
  data for births/deaths even while paused, and also notices simulation-time changes
  so the graph advances when there are no events. PopulationGraph draws the existing
  PopulationTracker history plus a current-count endpoint, with six species-colored
  legend entries, automatic Y scale, labeled axes, and at most the last 600 simulation
  seconds (one extra boundary sample connects the left edge). Before 60 seconds the
  X axis has a one-minute minimum span. Colors of very dark species are brightened
  for contrast while preserving hue. G toggles the chart.
- Graph plotting is a custom Scene2D widget: it temporarily ends the stage batch,
  draws lines through ShapeRenderer using stage coordinates, then restores the batch
  before labels and following actors draw. StatsPanel shows sim seconds, one-based
  day count, total entities, births including the initial population, all four death
  causes, and each species count. H toggles modal help listing all keys and tool use.

### Milestone 8 verification

| Test class | OOP concept | Pattern |
| --- | --- | --- |
| `sim.SimulationUiApiTest` | Tests valid/invalid spawn, caps, RNG/ID preservation, immediate removal/events, grid cleanup and stable nearest lookup | Factory; Observer; spatial query verification |
| `ui.PopulationGraphModelTest` | Tests paused event invalidation, immutable snapshots, automatic scale, ten-minute window and unsubscription | Observer verification |

Existing WorldClock and CameraController tests additionally check day count and
follow preserving smooth zoom while clamping. A local hidden-window OpenGL smoke
harness exercises actual Scene2D/Skin drawing, select/inspect/follow, pause/speed
buttons, UI right-drag capture, spawn/remove, graph/help drawing, and panel/minimap
clearance at 1280x720 and 960x640. The live interface also rendered at about 60 FPS.
The existing 5000-animal wall-time regression is run without the interactive viewer
open to avoid rendering contention; its original 50 ms bound is unchanged.

## Terrain visuals and day/night (Milestone 9A)

- This is presentation-only. Core was verified byte-for-byte against a source/test/
  build-file hash manifest captured before work. Tile biomes, terrain generation,
  habitats, entity state, population, WorldClock timing, and simulation behavior do
  not change. Decorative trees/cacti/rocks/flowers/snow are never LivingThings,
  grid entries, food, obstacles, selectable entities, or population counts.
- TerrainPainter reconstructs a continuous view field from existing core Tile samples
  using separable cubic B-spline weights over a 4x4 neighborhood. It evaluates that
  field at quarter-tile pixel centers in High quality, blending palette colors and
  stable color variation across biome boundaries. A two-tile sample halo and one
  pixel texture gutter produce matching neighbor samples on both axes. The 128x128
  interior is cropped from a 130x130 texture; linear filtering at either edge reads
  the adjacent world's gutter pixels instead of stretching or wrapping edge texels.
- Coordinate hashes mix X, Y and seed independently. Variation is reconstructed as a
  smooth field rather than abrupt tile-wide blocks; local procedural marks add grass
  blades/leaf flecks, sand speckle, snow sparkle, and rock/tundra shading. There are
  no per-frame random colors or x+y diagonal stripe functions on grass/desert.
- Ocean palette uses the sampled elevation to interpolate shallow turquoise and deep
  blue. A blended ocean/beach weight creates a soft pale foam band. The terrain-only
  shader adds a small continuous world-space shimmer to water-colored pixels, with
  shared time/world coordinates across chunk boundaries. It does not animate land
  detail. All textures retain opaque alpha for normal terrain coverage.
- A single daemon ThreadPoolExecutor paints CPU arrays and prop lists. It has a
  bounded 512-job queue, at most one pending job per resident chunk, and no GL calls.
  Requests abandoned by the camera are canceled; queued canceled tasks are removed.
  The existing core generation budget remains two chunks per frame. Render-thread
  processing uploads at most two completed textures per frame, with Pixmaps disposed
  immediately. Eviction cancels/disposes both worker and GPU state. Completed pixel
  arrays are handed off exclusively and released after upload.
- Quality switches retain each old texture until its replacement is ready; there are
  no blank-cache resets. Stale-quality results cannot replace the current target.
  F3 switches High (4 pixels/tile, full detail, shimmer, decorations) and Low (2
  pixels/tile, reduced detail, no shimmer or props). Both keep blended borders,
  linear filtering, bounded uploads, day/night color, and existing creature LOD.
- DecorationGenerator uses globally owned 8x8-tile cells with seeded jitter and
  biome-specific probabilities: forest trees, desert cacti, mountain rocks,
  grassland flowers, tundra snow patches. Placement/order is deterministic and
  independent of chunk generation order. Each cell belongs to one chunk, preventing
  duplicate props at borders. Geometry is generated into one small texture page.
- Decoration data travels with each completed raster and shares the chunk LRU lifetime.
  DecorationLayer culls props by the camera and hides them above zoom 1.3 or in Low.
  AnimatedEntityRenderer combines visible prop and entity commands in the same
  descending-foot-Y sort, so lower entities/props draw in front. Corpses and entity
  interpolation remain intact. Prop shadows use a radial-alpha oval rotated to the
  current sun direction; strength and direction change smoothly with the day phase.
- DayNightLighting reads WorldClock.dayFraction without advancing or changing it.
  Smooth cyclic palette keys give warm dawn/dusk, daylight, and dark-blue night.
  Terrain shader and prop/plant sprite colors use ambient light; animal sprites and
  distant dots retain extra light (night red channel stays above 0.7), preserving
  visibility. State icons, selection/cursor markers, UI and minimap remain readable.
  N disables lighting using neutral daylight; F3 and N are forwarded through the
  existing UI-first shortcut path and listed in H help.
- VisualSettings centralizes resolution/gutters, queue/upload/generation budgets,
  border blending, variation/detail strengths, water palette/depth/foam/shimmer,
  prop density/jitter/size/LOD, shadow dimensions/intensity, lighting colors/key times,
  and animal light retention. Changes never feed back into simulation settings.

### Milestone 9A validation and FPS

`./gradlew build` passes. New worker/presentation tests cover deterministic painting,
neighbor gutter equality on both axes, intermediate border colors and bounded edge
contrast, depth gradient, independent diagonal hashes, biome-correct prop placement,
clock-cycle lighting, night visibility, hotkeys, linear filtering, asynchronous
upload budgets, quality replacement, and eviction/shutdown disposal. Updated
ChunkTextureCache tests validate the new texture format rather than the old flat
nearest-filtered colors.

| Test class | OOP concept | Pattern |
| --- | --- | --- |
| `view.TerrainVisualsTest` | Tests pure view reconstruction, deterministic props/detail, seam samples, settings and lighting | Composition; Value Object verification |
| `view.ChunkTextureCacheTest` | Tests render-thread resource ownership, worker handoff, upload budget and quality transitions | Observer verification |

A local hidden-window OpenGL run rendered the actual map shader, sprites/props,
minimap, live simulation and Scene2D UI at 1280x720 with seed 42 and a 60 FPS cap.
Each phase had at least three seconds to stream/warm up, then a two-second FPS
sample. Results on this machine after the cubic blending refinement:

| Quality | Camera zoom | Visible/drawn chunks | FPS | 95th percentile render + simulation work |
| --- | ---: | ---: | ---: | ---: |
| High | 1.0 (default) | 60/60 | 60.04 | 3.566 ms |
| High | 2.0 (zoomed out) | 240/240 | 60.02 | 4.171 ms |
| Low | 1.0 | 60/60 | 59.99 | 2.618 ms |
| Low | 2.0 | 240/240 | 60.03 | 4.184 ms |

These are capped, settled-view measurements, not an uncapped hardware guarantee.
The first three phases had 539 entities; the final phase had 705 as the simulation
continued normally. A separate clock-driven 90-second night preview (paused only
for inspection) also rendered successfully with readable animals and 1550 entities.
No GL errors occurred. Local render exports are `build/terrain-9a-zoom-1.png`,
`build/terrain-9a-zoom-2.png`, and `build/terrain-9a-night.png`.


## Weather and disasters (Milestone 9B)

Weather and disaster effects live entirely in pure Java core; view only reads their
state and draws cosmetics. Terrain generation, habitats, species balance, terrain
textures and decorative props are unchanged. The default population RNG sequence
now includes two seed draws to isolate weather and disaster random streams.

- WeatherSystem implements enum-based State: each WeatherType supplies a shared
  immutable WeatherEffects configuration. Every 256x256-tile region has a seeded
  clock offset and a new state opportunity every 60 simulation seconds. The biome
  within that region restricts eligible natural states. Grassland has 30% rain,
  8% drought, 7% storm; forest has 35% rain, 7% storm; desert has 35% drought;
  tundra/snow have 50% snow, 5% storm. Remaining probability is clear. Other biomes
  are naturally clear. Consecutive periods may retain the same state.
- WeatherSystem takes an injected Random once and reads WorldClock through its
  update method. Coordinate/biome/epoch hashes select subsequent states without
  consuming random values during queries. Query order, chunk loading, rendering
  and camera movement cannot affect weather or population outcomes. Simulation
  synchronizes its own tick time into WorldClock before updating weather, preserving
  deterministic replay even when two simulations are advanced alternately.
- Simulation.weatherAt validates world coordinates and caches only immutable tile
  biomes (bounded to 65,536 entries); no chunks need be generated. Each entity gets
  its regional effects before behavior perception, lifecycle, movement and breeding.
  Forced weather applies everywhere until Auto/null restores natural states.
  Active disaster overrides take precedence; the newest applicable override wins.
  Ending a command restores underlying weather, including any manual force setting.

| State | Grass growth/spreading | Animal movement | Metabolism | Vision |
| --- | --- | --- | --- | --- |
| Clear | Normal | Normal | Normal | Normal |
| Rain | Energy growth 1.65x | Normal | Normal | Normal |
| Drought | No growth or spreading; loses 0.025 energy/s, dies at zero | Normal | Herbivores drain 1.35x | Normal |
| Snow | No growth or spreading | Speed 0.65x | All animals drain 1.25x | Normal |
| Storm | Energy growth 0.8x | Normal | Normal | Radius 0.55x |

Grass specializes a Plant weather-sensitivity hook; trees retain normal growth.
Plants override hazard response rather than requiring an instanceof/type chain.
Weather does not accelerate biological age or reproduction cooldown. WeatherEffects
contains effect multipliers and all disaster balance values; WeatherSystem has named
probability thresholds. Animal behavior strategies remain swappable and unchanged.

- Disaster is a receiver-bound Command with start(), update(dt), isFinished(), typed
  metadata and polymorphic environment/steering hooks. TimedDisaster validates input,
  rejects reuse, clamps its elapsed time and guarantees one DISASTER_STARTED and one
  DISASTER_ENDED notification. Commands advance only on simulation ticks, so pause,
  speed and frame partitioning apply normally. There are no automatic random disasters.
- Drought lasts 60 seconds and affects grassland/desert. Blizzard lasts 45 seconds
  and imposes snow on all land. Wildfire starts at radius 5, expands 2 tiles/s for
  35 seconds, kills plants in that radius using SpatialGrid, and makes animals within
  an extra 14 tiles flee at a 1.6 speed factor. Existing terrain/world movement guards
  still apply. Fire does not kill animals directly or change biomes/decoration data.
- Plague instantly kills round(population * fraction), default 25%, of the chosen
  living species. Sampling is shuffled without replacement using the simulation's
  isolated seeded disaster stream. Meteor instantly kills every living entity within
  24 tiles of the chosen point, including plants and animals. Both complete immediately.
- Simulation.triggerDisaster checks receiver ownership, starts the command, and
  immediately publishes/removes casualties even while paused. Normal tick casualties
  use the same cleanup, with one DIED event before each entity leaves the list/grid.
  New causes DROUGHT, WILDFIRE, PLAGUE and METEOR retain truthful statistics and feed
  the existing view-side death animations. SimEvent retains its entity constructor;
  disaster events instead carry a name, ID 0 and no species/cause. PopulationTracker
  ignores those notifications for population counters and retains disaster start
  history for graphs, including graphs constructed after a disaster.
- WeatherVisualModel samples a 12x8 view grid, exponentially fades weather weights,
  bilinearly interpolates them at cell boundaries, and retains fading fire snapshots
  after commands end. Visible fire emitters are culled and capped at 16. No visual
  code changes simulation time, randomness or entities.
- WeatherRenderer draws seeded falling streaks, drifting soft snow, warm drought
  tint, dark storm tint with short lightning flashes, and anchored screen-space
  flame/smoke particles. A single generated texture page and SpriteBatch serve all
  effects. Overlay vertices interpolate tint without overlapping rectangles or grid
  seams. Effects render above the world and below UI/minimap. Particle motion/fades
  use view time (cosmetics continue while paused); damage stays on simulation time.
  High caps total particles at 640 (480 weather + 160 fire), Low at 240 (180 + 60).
  VisualSettings contains quality budgets, fade/tint/rain/snow/lightning settings.
- ControlPanel's captured scroll area retains all existing controls and adds Force
  weather (Auto plus every state), Drought/Blizzard buttons, a separate plague species
  selector/button, and Wildfire/Meteor placement tools. Click the world once to place
  either area command; the cursor shows its initial radius and then returns to Select.
  Disasters are lower in the panel: scroll inside Controls. Weather indicators describe
  the camera center. Stats show weather, active commands and all death causes in a
  scroll area; panel bounds and the reserved minimap footprint stay unchanged.
- PopulationGraphModel observes events for invalidation and projects tracker start
  history into its ten-minute window. PopulationGraph marks each start with a labeled
  orange vertical line, independent of population scale. Instant disasters also get
  markers. Help documents the new controls; input order remains UI, minimap, camera,
  world tools, so clicking a disaster button never places one through the UI.

### Milestone 9B tests and default-weather survival

New WeatherSystemTest verifies same/different seeds, changing regional states,
query-order independence, all naturally eligible states, forced weather, frame
partitioning, pause, rain growth, drought loss/death and breeding suppression,
snow movement/metabolism, storm vision, and recovery when weather clears.
DisasterTest covers spreading fire/plant death/fleeing, exact seeded plague victims,
meteor radius/immediate paused removal, overlapping timed overrides, exactly-once
start/end events and timestamps, invalid commands, identity guards and tracker history.
Existing PopulationCycleTest now exercises default weather through its entire
600-second survival and replay checks; every death checks that no species goes extinct.
WeatherVisualModelTest covers fades, smooth spatial interpolation, culling, immutable
snapshots and budgets. PopulationGraphModelTest covers paused markers and time-window
expiry. No libGDX imports or dependencies enter core.

| New test class | OOP concept | Pattern |
| --- | --- | --- |
| `sim.WeatherSystemTest` | Tests weather State determinism and polymorphic lifecycle effects | State verification |
| `sim.DisasterTest` | Tests lifecycle abstraction, hazard polymorphism and event/counter isolation | Command; Observer verification |
| `view.WeatherVisualModelTest` | Tests read-only projection, temporal/spatial interpolation and bounded effects | Value Object verification |

Seed 42, default start population, natural weather, counts at every simulated minute:

| Minute | Deer | Rabbit | Wolf | Fox | Grass | Tree |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 0 | 25 | 40 | 6 | 8 | 400 | 60 |
| 1 | 25 | 44 | 6 | 8 | 1126 | 60 |
| 2 | 28 | 44 | 6 | 9 | 1400 | 60 |
| 3 | 29 | 43 | 6 | 9 | 1400 | 60 |
| 4 | 30 | 40 | 6 | 8 | 1400 | 60 |
| 5 | 29 | 39 | 6 | 9 | 1400 | 67 |
| 6 | 29 | 46 | 6 | 9 | 1400 | 67 |
| 7 | 30 | 45 | 6 | 9 | 1400 | 67 |
| 8 | 29 | 50 | 6 | 8 | 1400 | 67 |
| 9 | 29 | 51 | 6 | 8 | 1400 | 77 |
| 10 | 29 | 47 | 8 | 8 | 1400 | 77 |

The test prints the table to core/build/test-results/test/
TEST-com.ecosphere.sim.PopulationCycleTest.xml. SpeciesConfig stats/caps need no
retuning. The existing 5000-animal test retains its 50 ms average tick budget.

### Milestone 9B rendering and FPS checks

An actual hidden LWJGL3/OpenGL window rendered terrain streaming, lighting,
entities/props, the live simulation, minimap, Scene2D and weather at 1280x720,
High quality, default zoom 1.0, seed 42, with vsync off and a 60 FPS cap.
Each phase warmed for at least 3 seconds and sampled for 2 seconds. Final
measurements after fixing the tint seams:

| Scene | Particles | Entities | FPS | Render + simulation p95 |
| --- | ---: | ---: | ---: | ---: |
| Heavy rain (forced rain) | 480 | 539 | 58.82 | 12.521 ms |
| Wildfire (clear weather) | 160 | 537 | 59.96 | 4.153 ms |
| Snow + wildfire | 640 | 535 | 59.99 | 3.469 ms |
| Storm + wildfire | 640 | 535 | 60.04 | 3.338 ms |

These are local, capped measurements rather than an uncapped hardware guarantee.
All scenes stayed inside the particle budget with no OpenGL errors. Render exports
build/weather-9b-0.png through weather-9b-3.png were visually inspected, including
verification that the storm overlay has no grid seams. A separate UI smoke run
clicked all disaster buttons, placed fire/meteor through the world input chain,
verified plague species and force/Auto choices, graph/stat rendering, UI gesture
capture, and minimap clearance at 1280x720 and 960x640. Local harnesses/screenshots
remain ignored build artifacts, not new product tools.

## Save/load (Milestone 10A)

SaveService is the Memento caretaker. Domain originators construct explicit immutable
SaveData records through guarded snapshot/restore methods; Gson serializes those
records rather than walking live entities, callbacks, terrain or GPU resources.
Normal simulation rules and random consumption do not change. Core has no libGDX.

| Class | OOP concept | Pattern |
| --- | --- | --- |
| `sim.SaveData` | Immutable full-world snapshot excluding terrain/callbacks | Memento |
| `sim.SaveData.EntityData` | Identity, lifecycle, interpolation, weather and reproduction snapshot | Memento |
| `sim.SaveData.AnimalData` | Action timers, steering, food target and RNG snapshot | Memento |
| `sim.SaveData.BehaviorData` | Recursive immutable Strategy snapshot | Memento; Composite |
| `sim.SaveData.WeatherData` | Seeded regional weather snapshot | Memento; State |
| `sim.SaveData.DisasterData` | Active Command timer and location | Memento; Command |
| `sim.SaveData.PopulationData` | Counters, sampling schedule and historical Observer data | Memento |
| `sim.RandomState` | Encapsulated complete java.util.Random state | Memento adapter |
| `sim.SaveService` | Strict JSON and atomic file replacement | Memento caretaker |
| `sim.SaveService.SlotInfo` | Immutable slot metadata/error projection | Value Object |
| `sim.SaveService.SaveException` | Checked persistence failure boundary | — |
| `ui.WorldActions` | Application commands separate from Stage and core ownership | Command routing |
| `ui.SaveLoadPanel` | Slot metadata, save/load actions and seeded new-world input | Memento UI caretaker |
| `sim.SaveServiceTest` | Tests immutable snapshots, file errors and exact resumed replay | Memento verification |

### Version 1 data and restoration

- The root carries `version: 1`, an ISO-8601 UTC `savedAt` timestamp and terrain seed.
  Terrain tiles, noise permutations, chunks, rasters, textures and minimap pixels are
  regenerated. Custom injected terrain strategies cannot be reconstructed from a
  seed alone and saving them fails clearly rather than changing terrain on load.
- Tick count, sim/clock/event time, accumulator remainder, speed, pause, next factory
  ID, all historical allocated IDs, and ordered entities are saved. Clock time comes
  from that simulation's authoritative tick time. Day count/fraction derive from it.
  Wall-clock profiling and caches reset; entity order and skipped factory IDs survive.
- Entities retain species, ID, position, previous position for interpolation, age,
  energy, raw baby flag, reproduction cooldown, alive/death cause and applied weather.
  Species configuration is fixed by this game/format version. Parent/offspring lineage
  remains untracked. Animal data adds state, eating/resting timer, steering, live food
  target ID, catch RNG and its recursive behavior Memento. Dead food references are
  canonicalized to no target; perception clears them next tick anyway.
- LivingThing/Animal own their private state restoration. BehaviorStrategy exposes
  a Memento contract: Flee/Hunt/SeekFood are stateless; Priority preserves child order;
  Wander restores heading, turn, pause, decision timer and RNG without drawing a new
  heading. Built-in runtime swaps survive. Custom strategies/lambdas without a Memento
  fail saving clearly, preserving the old slot instead of silently changing behavior.
- RandomState encodes only java.util.Random's standard serial form as Base64 JSON
  strings, including the LCG and cached Gaussian. A strict object-input filter accepts
  only standard Random with small byte/depth/reference limits. No arbitrary simulation
  object graph is deserialized and no private JDK reflection/JVM opens flags are used.
  Simulation, disaster, catch and wander streams restore exactly; EntityFactory reuses
  the restored shared stream. Gaussian cache preservation is separately tested.
- WeatherSystem restores its seed, time and optional forced state. Active Drought,
  Blizzard and Wildfire restore original duration, elapsed time and location in order,
  without start(), damage, RNG draws or duplicate notifications. Completed plague and
  meteor effects reside in entities/counters/start history rather than active commands.
  Unsavable custom commands report an error. TimedDisaster owns its lifecycle Memento.
- PopulationTracker restores all counts/death causes, births, meals, full population
  and disaster-start histories, sample interval and next deadline. Loading recreates
  the spatial grid and reproduction callbacks without BORN events. IDs, entity order,
  callbacks and random streams therefore produce identical future ticks and events.

### Files and error boundary

Gson 2.13.2 is a pinned Java-only core implementation dependency. Its record DTO
support is used with strict JSON and unsafe construction disabled; see the
[official Gson guide](https://github.com/google/gson/blob/main/UserGuide.md).
Validation checks required fields/types/enums, complete counter maps, clocks, IDs,
positions, cooldowns, action/disaster timers, RNG payloads and historical totals/order.
Missing primitives cannot silently default to zero. Unknown versions report
`Unsupported save version ... (supported: 1)`. Missing/corrupt/truncated files and
filesystem errors become checked SaveException messages handled by the application.
Files are bounded to 64 MiB, JSON nesting to 64 levels and schema nesting to 48.

Saving captures immutable data between frames, validates its shape, writes a temporary
UTF-8 sibling, then atomically replaces the slot. Ordinary replacement is used only
when atomic moves are unsupported. Failure preserves the old slot and cleans up the
temporary file. Loading reconstructs and validates in isolation before activating
WorldClock or disposing the existing world. Failed loads retain world, clock and UI.

### Controls and ownership

- Files are `<user.home>/EcoSphere/saves/slot-1.json` through `slot-3.json`; the folder
  is created on first save. F5/F9 always save/load slot 1, even with seed input focused.
- Scroll in TAB Controls to Save / Load. Three selectable rows show local month/day,
  hour/minute and sim seconds, or Empty/Invalid save. Buttons use the selected slot,
  which survives loading. Metadata is refreshed after actions, not read each frame.
- New World accepts any signed 64-bit seed. Random fills the field using UI-only
  randomness; New World starts the default population/time/speed. Invalid input keeps
  the current world. Success/error messages last six seconds; H lists the controls.
- WorldActions queues desktop work to frame boundaries so Stage input dispatch never
  disposes itself. Action-frame and next-frame deltas are excluded from catch-up;
  file I/O time does not jump the simulation. Pause, speed and remainder are preserved.
- Successful replacement disposes old UI/Observers, corpse tracks, particles, terrain
  workers/textures and minimap resources, then binds the new world. Camera starts at
  center; selection, corpse animation and cosmetic time reset. Visual quality and
  lighting preferences stay. No presentation state feeds back into simulation.

### Validation

SaveServiceTest covers all species, pause/speed/remainder, weather, multiple active
commands, population history, no terrain payload, slot metadata, unknown versions,
missing fields/wrong types/enums, invalid RNG/lifecycle data, missing/truncated/non-JSON
files, write failures, prior-file preservation and timed EATING/RESTING strategy swaps.
The continuation test saves at tick 1000 with a remainder and active fire/drought,
loads, advances 150 seconds, then compares plague, snow, spawning and natural-weather
ticks. Full Mementos and every later event match exactly. Saving never consumes RNG.

A hidden LWJGL3/OpenGL application check used isolated build-directory saves and
clicked F5/F9, slot-3 Save/Load, seed input, Random and New World. It checked timestamps,
keyboard focus, world/input/resource replacement and clear missing/corrupt/version/seed
errors that preserve the running world. No GL errors occurred. The inspected export
is `build/save-load-10a.png`; harnesses and test saves remain ignored build artifacts.
The full Gradle build passes, including the unchanged 5000-animal 50 ms tick budget
(latest full-run result: 42.219 ms/tick). No threshold was loosened.

## Threading and performance (Milestone 10B)

| Class | OOP concept | Pattern |
| --- | --- | --- |
| `sim.SimulationRunner` | Encapsulated single-owner worker, FIFO actions and joined lifecycle | Producer-Consumer; Command queue |
| `sim.SimulationRunner.Snapshot` | Transitively immutable publication and timing/event envelope | Value Object; Memento transfer |
| `sim.SaveData.LodData` | Immutable deterministic scheduling configuration | Memento |
| `sim.SimulationRunnerTest` | Tests ownership barriers, deterministic ticks, immutable data, LOD replay and shutdown | Producer-Consumer verification |

- SimulationRunner exclusively owns the running Simulation. A dedicated named worker
  advances fixed 0.05-second intervals. Rendering never calls advance/update. Speed
  scales simulation time within those intervals; pause still permits command draining
  and snapshot publication. There is no variable render delta in simulation physics.
- ConcurrentLinkedQueue accepts FIFO commands. AtomicReference publishes an immutable
  snapshot after each worker cycle. Render/UI retain a separate reconstructed world:
  no entity, grid, Random, tracker, active command, event bus or chunk cache is shared
  with the running owner. Simulation presentation methods route mutations to the queue
  and queries to the newest render-owned copy. Selection refreshes by stable ID.
- Presentation transfers reuse immutable SaveData DTO structure but intentionally use
  placeholder RNG/strategy internals: they contain display state, not a resumable save.
  Only the worker captures real causal Mementos for saving. This avoids serializing
  thousands of Random streams each tick. Ages/species/baby flags determine immutable
  display size. Entity previous/current positions support interpolation by snapshot age.
- Event notifications travel in the immutable envelope. An atomic acknowledgement
  retires consumed event prefixes without losing notifications when rendering skips
  publications. The render event bus feeds corpse animation and graph invalidation.
  Fire emitters use stable location/start-tick identity across reconstructed commands.
- Spawn, remove-by-ID, weather/disasters, pause/speed, saving and preparation of load/
  new-world replacements run on the owner queue. Rendering installs completed replacement
  Mementos after joining the old worker and disposes old presentation resources. Exit
  stops, unparks and joins the worker. WorldClock is now a thread-scoped Singleton:
  the simulation clock and render-copy clock cannot overwrite one another.
- Optional L toggles simulation LOD (default disabled). Beyond configurable radius
  600 around camera focus, update eligibility is `(tick - entityId) mod 4 == 0`;
  eligible entities integrate four timesteps. Near entities update every tick. A reused
  schedule list bounds tick allocation. Terrain guards, hazards and population caps
  remain enforced. Seed plus the same tick-indexed command/focus trace is reproducible;
  camera-dependent LOD intentionally changes outcomes when camera input changes.
  With LOD disabled, camera movement and render cadence never affect simulation.
- Save format 2 adds LodData. Format-1 files migrate to disabled LOD with default focus
  and radius; unsupported versions still fail clearly. Full causal save/load replay
  remains tested. UI/particle/camera state remains outside saves.
- SpatialGrid caches boxed keys for the world's standard cell range, eliminating
  repeated key allocation in common queries. Squared-distance inclusion avoids hypot.
  Perception requests owned unordered results and applies its existing distance/ID
  ordering, avoiding a redundant full-result ID sort and immutable copy. Public
  queryRadius still returns immutable ID-ordered results.
- The status overlay adds average/max owner tick milliseconds, snapshot age and render
  FPS. The live worker timings cover commands and physics; separate publication and
  presentation-copy costs are outside that physics measurement.

### Milestone 10B verification and profile

The paired headless profile used the preceding commit and current code, Java 21,
512 MiB heap, the same 5,000 animals, flat terrain, seeded positions, 30 warm-up ticks
and 100 measured ticks. LOD was disabled in both runs. It measures the complete core
advance call, excluding rendering/publication, with identical workload and no relaxed
performance threshold:

| Version | Average tick | Worst tick |
| --- | ---: | ---: |
| Before | 44.669 ms | 64.233 ms |
| After | 31.251 ms | 49.078 ms |

The ordinary 5,000-animal regression also passed at 30.994 ms average. Runner tests
compare exact causal state after commanded ticks with different snapshot-polling
rates, FIFO ordering, repeated worker start/join, rejected post-close commands,
transitive snapshot immutability and LOD restoration/replay. A real hidden LWJGL3
check exercised queued save/load, rapid new-world/load requests and rendering, checked
one active simulation worker and zero after joined shutdown. Core has no libGDX imports.

## Forbidden-terrain navigation fix (Milestone 12A)

| Class | OOP concept | Pattern |
| --- | --- | --- |
| `behavior.SteeringProcessor` | Abstract composable steering transformation; identity supplies the wrapped operation | Decorator contract |
| `behavior.ObstacleAvoidance` | Encapsulated deterministic probes, goal progress, waypoint and ignore timers | Decorator; Memento originator |
| `sim.SaveData.AvoidanceData` | Immutable navigation memory for exact resumed movement | Memento |
| `behavior.ObstacleAvoidanceTest` | Tests delegation, water avoidance, corner resting, ignored goals and restored memory | Decorator verification |
| `sim.ObstacleAvoidanceRegressionTest` | Tests seeded pursuit, forbidden-biome safety, actual escape and replay | Deterministic regression |

### Reproduce before changing movement

The new headless fixture puts a seeded Rabbit at (109.5,109.5) and a hungry Wolf
at (104,100), with normal flee/hunt/wander strategies. A lake has a horizontal
barrier at y=105..108 and an eastern arm at x=110..112; mountains form the northern
edge at y=110..113. There is a one-tile-high land corridor with an opening to the
west. This isolates the old axis-slide failure at a lake/mountain corner.

It runs 2,000 navigation ticks at 0.05 seconds (100 sim seconds). A stuck window is
net displacement below 0.5 tile over 100 ticks (5 seconds), with no EATING or RESTING
state anywhere in that window. Unique stuck animals and animal-windows are counted
separately. Navigation ticks run perception, lifecycle, movement and grid updates;
combat/reproduction are deliberately omitted so a catch cannot remove the blocked
prey and turn a broken navigation test green. The test also requires both animals
to stay alive, avoid ocean/mountain on every tick, and make excursions over 10 tiles.

| Measurement | Before fix | After fix |
| --- | ---: | ---: |
| Unique stuck animals | 2 / 2 | 0 / 2 |
| Stuck five-second windows | 38 / 40 | 0 / 40 |

The original test was executed and failed before production code changed. After the
fix, rabbit/wolf maximum excursions are 169.726/131.522 tiles. A second identical
seeded run must match complete entity Mementos, including navigation and RNG memory.
The counts are a regression-fixture measurement, not a guarantee that an isolated
island or every arbitrary concave terrain formation is globally navigable.

### Shared steering decorator and recovery

Animal applies ObstacleAvoidance after all decision strategies and disaster steering,
before its existing quarter-tile movement checks. It does not wrap only Wander or
change species decision priorities. Runtime strategy swaps therefore retain avoidance.
SteeringProcessor.identity is the stateless wrapped operation; the decorator delegates
first, then transforms the result. Core uses no libGDX types or new random draws.

- The usual path tests forward, +/-30 and +/-60 degrees. Look distance is at least
  0.75 tile and otherwise speed * speedFactor * max(0.2 seconds, dt). Rays sample the
  intervening path every 0.5 tile, including the endpoint, rather than checking only
  a distant tile across a thin obstacle. The first fully free ray is the closest
  tested direction to desired steering. Equal-angle preference is stable by entity ID.
- If the five rays are blocked, recovery scans a full set of 30-degree directions
  plus absolute cardinal directions. Longer speed-scaled rays cover two seconds of
  travel. Cardinals allow a narrow horizontal/vertical shore corridor to be followed
  even when every direction relative to the desired heading clips a bank. The ray
  with the most open space defines a valid land waypoint held for up to two seconds.
- Every two seconds of active movement, displacement under 0.5 tile triggers recovery.
  For a live food goal, failure to improve distance by 0.25 tile for two seconds also
  triggers it. Recovery favors a free flank/opposite half-plane and ignores the
  blocked food ID for four seconds. Perception excludes that food while normal
  wander/flee behavior and the temporary waypoint take over. Threats are never
  removed from perception by this food-ignore rule.
- If less than 0.75 tile of safe space is available, the animal enters guarded RESTING
  for 0.5 seconds with no steering. This permits a cornered prey to freeze and retry
  without boundary jitter. Deliberate zero-speed eating/resting behavior is preserved.
- Effective wander destinations receive the same sampled valid-land projection and
  recovery as other movement. A desired wander heading into water never bypasses the
  decorator. The original segmented collision checks, axis slide and world clamp stay
  as the final safety net; plants receive no navigation behavior.

### Persistence and validation

Save format 3 adds AvoidanceData to animal Mementos: progress anchor/window, best goal
distance and ID, no-progress timer, detour waypoint/timer, ignored target ID/timer.
Full saves and presentation copies restore that memory. Versions 1/2 migrate with
fresh navigation memory; a migration test checks that all other state is preserved.
Old saves use the corrected navigation algorithm after loading. Version-3 continuation
remains exact with the same inputs. No species stats, terrain generation, UI or view
logic changes were needed.

Tests cover decorator delegation, forward-free rays, blocked paths, genuine corner
resting, forbidden world edges, temporary food exclusion, safe wandering, memory
round-trip, the failing-before regression, same-seed replay and old-save migration.
Existing whole-simulation movement safety, threaded determinism, save/load continuation,
population survival and the unchanged 5,000-animal 50 ms average-tick budget also run.
The benchmark retains 30 warm-up and 100 measured ticks, flat terrain, 5,000 seeded
animals and disabled LOD; it measures core updates, not rendering/publication overhead.
Final `./gradlew build` result: 129 passing tests, no failures. The 5,000-animal
benchmark measured 35.726 ms/tick against its unchanged 50 ms average limit.

## Milestone 12B: readable sprites and compact UI (historical; presentation reverted)

The layout, camera, enlargement and outline changes in this historical section
have been reverted by the presentation restoration described at the end of this
document. Grouped graph scaling and shared species colors remain.

This milestone changes presentation only. Every core source, test and build file is
byte-for-byte unchanged; no read-only getters were needed. Core remains independent
of libGDX. Sprite dimensions and hit areas below are view values, never collision,
steering, energy, habitat or spawn parameters. UI commands still pass to the owner
thread and all inspection/chart reads still use the existing presentation snapshot.

| Class (source path) | OOP concept | Pattern / responsibility |
| --- | --- | --- |
| [VisualSettings](view/src/main/java/com/ecosphere/view/VisualSettings.java) | Encapsulation | Owns species multipliers, exact base colors, outline widths and distant-dot thresholds. |
| [AnimatedEntityRenderer](view/src/main/java/com/ecosphere/view/AnimatedEntityRenderer.java) | Composition | Applies display size to bodies, shadows, bob and culling; eight offset sprite passes make a thin dark outline (2px predators, 1px other animals/trees). |
| [PlaceholderSprites](view/src/main/java/com/ecosphere/view/PlaceholderSprites.java) | Encapsulation | Uses the shared base-color source for generated world artwork. |
| [DecorationLayer](view/src/main/java/com/ecosphere/view/DecorationLayer.java) | Composition | Outlines decorative forest trees too, with one camera-scaled pixel. |
| [CameraController](view/src/main/java/com/ecosphere/view/CameraController.java) | Encapsulation | Starts with a 25-tile vertical viewport; clamps zoom to 0.65–8 while retaining cursor anchoring and world bounds. |
| [Minimap](view/src/main/java/com/ecosphere/view/Minimap.java) | Encapsulation | Reserves a 160px map plus its existing border/margin. |
| [GameUi](ui/src/main/java/com/ecosphere/ui/GameUi.java) | Composition, encapsulation | One collapsed strip and one tab page; owns responsive bounds, top bar, scale, diagnostics, help, tooltip and captured gestures. |
| [ControlPanel](ui/src/main/java/com/ecosphere/ui/ControlPanel.java) | Composition | Retains pause/speed and map tools; weather and saves move to their dedicated pages. |
| [DisasterPanel](ui/src/main/java/com/ecosphere/ui/DisasterPanel.java) **new** | Composition | Existing Command clients for weather, drought, blizzard, wildfire, plague and meteor. No disaster rules change. |
| [InspectorPanel](ui/src/main/java/com/ecosphere/ui/InspectorPanel.java) | Encapsulation | Live snapshot inspection with wrapping energy text and compact follow control. |
| [SaveLoadPanel](ui/src/main/java/com/ecosphere/ui/SaveLoadPanel.java) | Composition | Existing Memento commands and three slots, relocated to the sidebar. |
| [StatsPanel](ui/src/main/java/com/ecosphere/ui/StatsPanel.java) | Encapsulation | Compact snapshot counts, exact-color swatches, births, paired death causes and active disaster summary. |
| [GeneratedSkin](ui/src/main/java/com/ecosphere/ui/GeneratedSkin.java) | Encapsulation | Generated translucent panel and rimmed species swatch; owns GPU resources. |
| [PopulationGraphModel.Data](ui/src/main/java/com/ecosphere/ui/PopulationGraphModel.java) | Encapsulation, immutability | Observer projection derives an independent maximum for each chosen group. |
| [PopulationGraph](ui/src/main/java/com/ecosphere/ui/PopulationGraph.java) | Composition | Animals/Plants group toggle and linear/log1p axis, preserving the ten-minute window and disaster markers. |
| [WorldInteractionController](ui/src/main/java/com/ecosphere/ui/WorldInteractionController.java) | Encapsulation | Display-size selection/remove hit areas, scaled highlight ring, hover lookup and pointer blocking, using render-owned copies only. |
| [EcoSphereApplication](desktop/src/main/java/com/ecosphere/desktop/EcoSphereApplication.java) | Composition | Supplies shared VisualSettings and focuses the initial camera on the animal nearest the world center without changing the world. |

### Layout and readability decisions

At 1280x720, zoom 1 shows 44.4x25 tiles. Animals use 2.5x (deer/wolf)
or 2.7x (rabbit/fox) view multipliers; trees 2.5x, grass 0.8x. Existing
age-based baby scaling is preserved. Dots appear only from zoom 5 and have at
least four physical pixels of diameter. The outline is independent of T's
shadow/icon toggle. Atlas regions remain unmodified; left facing is still mirrored
per draw. Species legend swatches use the same RGB as bodies, with a light outer
rim for dark tree colors. Lighting can tint world sprites naturally.

The sidebar starts as a 32px strip. Its five buttons (I, C, S, !, V) open Inspect,
Controls, Stats, Disasters and Save/Load. TAB toggles the last page. Expanded width
is min(280px, 23% of screen width), height 72% of the screen; a 24px physical top
bar stays separate. Essential Stats needs no scrolling at supported scales for the
default population. The shared page can scroll longer inspector/save/disaster
content. UI scale 0.75/1/1.25/1.5 changes panel content, while fixed physical bounds
preserve the world viewport. The top bar stays 24px so it cannot grow into a panel.

G's 360x160 chart sits 12px left of the minimap. Opening the chart collapses the
sidebar; opening a sidebar page hides the chart, so the large-panel footprint
stays under approximately 25% including the top bar and minimap on tested sizes.
The Animals axis excludes plants; the Plants axis excludes animals. Log mode uses
log1p, displaying zero safely. F12 reveals tick avg/max, snapshot age and chunk
counts. F3 also toggles High/Low quality. H documents the new navigation.

Input remains UI → minimap → camera → world tools. A captured pointer stays in the
UI for its whole gesture, even after leaving a panel. Invisible sidebar content is
untouchable. Hover text is suppressed over panels/minimap. Selection and Remove
use sprite-sized presentation bounds so enlarged bodies can be clicked visibly.
The app and demo preset both start with graph hidden and sidebar collapsed; this
supersedes Milestone 11's open-graph preset, while C still toggles the camera tour.

### Validation and captures

JUnit covers independent group maxima, zero/log axis projection, the new default
viewport and the adjusted camera/minimap coordinates. Existing core determinism,
save/load and simulation tests remain unchanged. A real LWJGL3 check at 1280x720
renders the default view, Inspect, Controls, Stats, chart groups/log, H help and
far LOD; it selects a displayed animal and checks F12 toggling. It resizes the
actual game to 960x640 and checks all four UI scales, <=280px sidebar width,
<25% sidebar coverage and zero essential Stats scroll range. Disposal stops the
simulation owner normally; no GL errors occurred.

Warmed High-quality seed-42 runs, live simulation, hidden 1280x720 LWJGL3 window,
60 FPS cap, vsync off: **approximately 60 FPS at default zoom and at zoom 8** (59.97–60.01 across repeat runs), measured
by wall time over 180 frames after warmup. An initial cold check measured 46.53 /
52.23 FPS; texture generation, JIT and host load affect startup, and captures/resizes
can lower the displayed one-second FPS counter. These are this machine's measured
results, not a cross-hardware guarantee.

Captured PNGs: [before](docs/screenshots/readability-before.png),
[after](docs/screenshots/readability-after.png), and
[Stats sidebar](docs/screenshots/readability-stats.png). Both runs use seed 42;
the old demo camera and new animal-focused camera differ in framing and sim time.
The comparison illustrates layout and visibility, not synchronized simulation ticks.

Final `./gradlew build`: **131 tests passed, zero failures/errors/skips**.
SHA256 comparison matched all **99 core files**; `git diff --check` passed.

## Milestone 12C: whole-world ecology and migration

WorldPopulator replaces center-radius initialization. It samples a 4x4 grid in every
64x64 region of the 4096x4096 world, estimates each biome's area fraction, and builds
weighted regional patches. PopulationConfig's table gives expected species counts
per all-one-biome region. Species totals are scaled toward 2,000 animals and 5,600
plants, then stratified weighted samples distribute each species across the entire
map. Region, biome and species iteration orders are explicit. Injected Random is
used for placement and the stratified offset; factory creation still owns behavior
random streams. Terrain sampling never loads simulation chunks. No center fallback
or population rescue/spontaneous replenishment is used.

| New class / source path | OOP concept | Pattern / responsibility |
| --- | --- | --- |
| [WorldPopulator](core/src/main/java/com/ecosphere/sim/WorldPopulator.java) | Composition, dependency injection | Builds an initial world through Simulation's guarded spawn API using the supplied terrain and Random. |
| [PopulationConfig](core/src/main/java/com/ecosphere/sim/PopulationConfig.java) | Encapsulation | One immutable regional biome/species density table plus budgets, placement settings, mountain edge width and plant cadence. |
| [Camel](core/src/main/java/com/ecosphere/species/Camel.java) | Inheritance, polymorphism | Herbivore of desert shrubs; overrides the environmental-drain hook with configured drought tolerance. |
| [Goat](core/src/main/java/com/ecosphere/species/Goat.java) | Inheritance | Herbivore configured for tundra/mountain edges and grass; mountain-capable movement follows its habitat configuration. |
| [PolarBear](core/src/main/java/com/ecosphere/species/PolarBear.java) | Inheritance | Predator configured for tundra/snow, with Goat and Rabbit prey. |
| [Shrub](core/src/main/java/com/ecosphere/species/Shrub.java) | Inheritance | Edible desert Plant with drought-resistant growth and spreading configuration. |
| [MigrationConfig](core/src/main/java/com/ecosphere/behavior/MigrationConfig.java) | Encapsulation | Food deficit threshold, wait, search distance, timeout, arrival and retry staggering. |
| [MigrateBehavior](core/src/main/java/com/ecosphere/behavior/MigrateBehavior.java) | Interfaces, encapsulation | Strategy + Memento: tracks low-food duration and a persistent long-range waypoint. |
| [BiomePopulationReport](core/src/main/java/com/ecosphere/sim/BiomePopulationReport.java) | Immutability | Deep immutable aggregate of actual occupied biomes; headless balance tests sample it every minute. |
| [MinimapPopulationModel](view/src/main/java/com/ecosphere/view/MinimapPopulationModel.java) | Encapsulation, composition | Projects immutable EntityData snapshot records into grouped normalized dots, retaining no LivingThing objects. |
| [SpeciesSelectBox](ui/src/main/java/com/ecosphere/ui/SpeciesSelectBox.java) | Inheritance | Scene2D specialization adds exact world-color swatches to selected entries and the spawn popup. |

### Habitats, feeding and limits

Existing animal habitats/prey are unchanged. Grass additionally accepts TUNDRA,
which is required for sparse tundra grass and Goat food. Its tundra density is 1.1
versus 4.5 in grassland and 4.0 in forest. Trees retain their existing habitat.
Camel accepts DESERT and eats SHRUB; Goat accepts TUNDRA/MOUNTAIN and eats GRASS;
PolarBear accepts TUNDRA/SNOW and eats GOAT/RABBIT. SpeciesConfig.acceptsHabitat
requires mountain spawn/reproduction sites to be within three cardinal tiles of
non-mountain land. Goat can subsequently cross mountains; other animals still
cannot enter ocean/mountains. The existing obstacle decorator probes through the
animal's traversal contract, so every strategy respects the same capability.
Camel's override uses 0.75x drain during drought versus the normal herbivore 1.35x.
Shrub inherits drought-resistant Plant growth, while Grass retains weather effects.

SpeciesConfig still owns stats, reproduction and per-species hard caps. Grass's
cap is 6,000, Tree's 700, Shrub's 1,500; the new animal caps are Camel 600, Goat 650,
PolarBear 350. Existing animal caps remain compatible with bulk performance tests.
Natural spawning/reproduction also observes global budgets of 2,500 animals and
8,000 plants. Direct addEntity remains the explicit testing/import hook enforcing
per-species caps; UI spawn and ordinary offspring use the global-budget checks.
This permits the pre-existing 5,000-animal stress test without enabling natural
runaway growth. Failed habitat/cap validation consumes no RNG or entity IDs.

### Strategy composition and saved state

Herbivores compose Flee > SeekFood > Migrate > Wander; predators compose Hunt >
Migrate > Wander. BehaviorStrategy.observe and PriorityBehavior's broadcast let
migration see every perception tick even when a higher-priority behavior wins.
Finding local food or recovering energy resets scarcity. Energy below 65% with no
food in vision for eight seconds activates migration; an ID-based offset of up to
0.95s spreads searches. A spatial query up to 384 tiles selects the nearest valid
food (ID breaks ties). If none is indexed, deterministic coarse habitat probes
select a traversable biome capable of hosting its configured food. The fallback
seeks potential habitat, not a guaranteed food source. Waypoints last up to 45s;
arrival within five tiles resets the search. Migrating animals remain WANDERING
for existing animation compatibility. Every result passes through ObstacleAvoidance.
No camera position or wall-clock time participates in migration.

Migration uses recursive BehaviorData Mementos: scarcity duration and a
MIGRATE_TARGET child containing x/y and travel lifetime. It consumes no new random
stream. Save version 4 retains the record shape but identifies the expanded species
vocabulary and deterministic plant schedule. SaveService upgrades versions 1/2 as
before, then version 3 expands current/historical counters with zeros for missing
species. Legacy behavior chains retain their saved strategy composition; newly
created animals receive migration. Version-4 continuation restores waypoint,
scarcity, avoidance, Random, tick phase and cooldowns exactly. Terrain and camera
caches remain derived and unsaved. Historical balance rules from older versions
are not reimplemented.

### Deterministic scheduling and presentation

All plants (near and far) update once per ten ticks at (tick-id) modulo 10, using
0.5s accumulated lifecycle steps. This deliberately avoids any camera-dependent
plant schedule; the coarse phase is restored from saved tick and stable ID. Plant
reproduction is checked on those scheduled updates. Animals retain 20Hz updates
unless the existing optional animal LOD is explicitly enabled; it remains off by
default. World weather/hazards and dead collection still run each tick. Camera
motion with animal LOD disabled cannot change the population or RNG sequence.
As with existing coarse LOD, lifecycle events are quantized to the scheduled step.

Factory and SpeciesConfig are the only species construction/configuration switches;
no simulation species instanceof chain was added. Four distinct generated sprite
shapes and colors participate in the existing atlas/state system. The placeholder
page reserves a utility row after all species, avoiding frame/shadow overlap as
species count grows. VisualSettings, graph groups/legends and the colored spawn
selector include the new species. Stats uses compact text on small scaled panels
so all ten species and essential counters fit. B toggles minimap dots: green-teal
herbivores, coral predators, gold plants, with plants drawn first. Desktop sends
published immutable EntityData lists to the view model at snapshot consumption;
the minimap never reads the simulation owner's mutable entity collection.

### Validation

Tests cover seeded whole-world population/habitats/all quadrants, the density table,
Factory subclasses, actual Shrub/Grass/Goat feeding and diet rules, camel drought
adaptation, goat mountain capability/edge placement, migration activation/reset,
active-waypoint JSON continuation, independent plant cadence, immutable biome
reports, atlas coverage/unique shapes, grouped snapshot minimap data, and existing
full-world save/load, thread replay and obstacle safety regressions. The ten-minute
seed-42 test checks extinction at each death event and caps at every birth, writes
minute-by-minute species/biome counts, and enforces average tick time below 40ms.
The separate 5,000-animal stress test retains its original workload/budget.

A real hidden LWJGL3 run verified all new artwork, colored spawn popup, seven-animal
chart legend, B snapshot dots and essential Stats without scrolling at 960x640 / 1.5x.
The exact per-minute report and measured counts/timings are in
[POPULATION_12C.md](docs/POPULATION_12C.md).

Final validation: `./gradlew build` passed **141 tests**, zero failures/errors/skips.
Seed 42 starts with **1,994 animals + 5,593 plants = 7,587 entities**; after ten
simulated minutes: **2,495 animals + 8,000 plants = 10,495**. No extinction or cap
violation occurred. The 12,000-tick full-world run measured **19.590 ms average,
95.268 ms maximum** (40ms average budget). The existing 5,000-animal benchmark
measured **37.263 ms average** with its unchanged 30 warm-up / 100 measured ticks.
Profiling excludes render/snapshot publication and report sampling; max includes
JVM/GC/host effects. Deterministic continuation, legacy save upgrades and thread
replay tests passed. `core/src` contains no libGDX imports; `git diff --check` passed.

## Milestone 12D: physiological needs and social aggregates

Core remains pure Java. Owner-thread decisions use fixed simulation time and seeded
streams; rendering consumes published immutable EntityData and GroupData. The new
systems add no camera or wall-clock input to simulation logic.

| Class / source | OOP concept | Pattern / responsibility |
| --- | --- | --- |
| [SpeciesConfig.Needs / SocialKind](core/src/main/java/com/ecosphere/species/SpeciesConfig.java) | Encapsulation, immutable configuration | Per-species thirst rate, nocturnal flag, group kind and named physiology/social tunables. Camel's water rate is substantially lower. |
| [BehaviorKind](core/src/main/java/com/ecosphere/behavior/BehaviorKind.java) | Abstraction | Vocabulary for the ordered, configurable behavior profile. |
| [BehaviorProfiles](core/src/main/java/com/ecosphere/behavior/BehaviorProfiles.java) | Composition | Constructs a PriorityBehavior Composite from ordered data, preserving runtime strategy swapping. |
| [DrinkBehavior](core/src/main/java/com/ecosphere/behavior/DrinkBehavior.java) | Interfaces, encapsulation | Strategy in urgent/normal slots; both use Animal's shared saved shoreline waypoint. |
| [SleepBehavior](core/src/main/java/com/ecosphere/behavior/SleepBehavior.java) | Interfaces | Strategy chooses safe inactivity from WorldClock and local/shared threats, transitioning to SLEEPING. |
| [HerdBehavior](core/src/main/java/com/ecosphere/behavior/HerdBehavior.java) | Composition | Strategy combines leader cohesion, separation from neighbors and leader-heading alignment. |
| [PackBehavior](core/src/main/java/com/ecosphere/behavior/PackBehavior.java) | Composition | Strategy reuses social steering after higher-priority needs and feeding. |
| [Herd](core/src/main/java/com/ecosphere/entity/Herd.java) | Encapsulation | Aggregate owns identity, guarded membership, oldest healthy leader and shared derived threat. |
| [Pack](core/src/main/java/com/ecosphere/entity/Pack.java) | Inheritance, polymorphism | Aggregate specializes flank approach points and meal sharing, without animal-type dispatch in action logic. |
| [SocialSystem](core/src/main/java/com/ecosphere/sim/SocialSystem.java) | Composition | Deterministic aggregate recruitment, cleanup, shared observations and ID-based restoration. |
| [WaterLookup](core/src/main/java/com/ecosphere/world/WaterLookup.java) | Encapsulation | Lazy per-32x32-chunk index of exact land tile centers cardinally adjacent to ocean. |
| [Animal / AnimalState](core/src/main/java/com/ecosphere/entity/Animal.java) | Encapsulation, State | Owns guarded DRINKING/SLEEPING transitions, thirst, dehydration, action interruption and shared water-target memory. |
| [LivingThing](core/src/main/java/com/ecosphere/entity/LivingThing.java) | Encapsulation | Records parent ID and lifetime offspring count before publishing natural birth events. |
| [SaveData.NeedData / GroupData / SocialData](core/src/main/java/com/ecosphere/sim/SaveData.java) | Immutability | Mementos retain thirst/timers/water destinations, aggregate identities/members/leader, and the next group ID. |
| [EntityAnimationModel](view/src/main/java/com/ecosphere/view/EntityAnimationModel.java) | Encapsulation | Production frame states come directly from immutable entity records; independent animation clocks remain view-owned. |
| [SocialDebugRenderer](view/src/main/java/com/ecosphere/view/SocialDebugRenderer.java) | Composition | V toggles snapshot-only leader links and the nearest animal's effective vision circle. |
| [PlaceholderSprites / AnimationDefinition](view/src/main/java/com/ecosphere/view/PlaceholderSprites.java) | Encapsulation | Generated drink/sleep animations, zzz/drop icons, and an atlas utility row sized from actual frame totals. |

### State, Strategy and Composite

The default profile is data, not a nested need-selection tree:

`FLEE → URGENT_DRINK → FOOD → DRINK → SLEEP → SOCIAL → MIGRATE → WANDER`.

Herbivore's food strategy is SeekFood; Predator's is Hunt. SOCIAL constructs Pack
cohesion for the configured pack kind, otherwise Herd cohesion (which is inapplicable
without membership). BehaviorProfiles accepts an alternative ordered list, and
Animal.setBehavior still replaces the entire Strategy at runtime. PriorityBehavior
uses the first applicable result, including a deliberate zero-speed sleep/drink.
Emergency threats or critical thirst interrupt a short eating/rest action; ordinary
needs respect its duration. Sleep/Drink do not lock an action timer, so threats can
wake/interrupt them on the next tick. All steering passes through ObstacleAvoidance.

Thirst is normalized 0..1. SpeciesConfig owns all physiological parameters: normal
thirsty 0.55, urgent 0.85, severe 0.95; desert/drought multipliers 1.8/1.7. Camels
rise at 0.00025/s versus 0.0014–0.0022/s in other animals. Initial ID-based thirst
variation avoids simultaneous searches without consuming RNG. Severe thirst
multiplies energy drain; 45 seconds at maximum thirst is fatal, independently of
energy supply. Depletion while severely thirsty is also DEHYDRATION.

WaterLookup scans each requested chunk once, retaining compact shoreline coordinates.
The cache is bounded by the finite world's 16,384 chunks and never loads ChunkManager
or GPU resources. Searches choose the nearest land tile within the configured 128-tile
radius, breaking equal distances by packed tile coordinate. Missing water is retried
after eight sim seconds. Animal stores the destination/retry timer, shared by both
Drink slots. Drinking requires occupation of that indexed shore tile, avoiding both
water entry and floating-point arrival stalls; thirst falls at 0.22/s. The derived
terrain index is not saved and its warmth never affects the chosen destination.

Diurnal animals rest in the night half-day (fraction >=0.5); wolves/foxes are
nocturnal and rest by day. Sleep reduces energy drain to 25% and vision to 35%.
A visible predator prevents sleep, and Flee has first priority. Group alarms can
wake members beyond their individual reduced vision. A safe current location is
the rest spot; when threatened, the animal flees until a safe location is reached.

### Herd and Pack as aggregate objects

Deer, Goat and Camel form same-species herds of up to 12. Wolves form packs of 3–6;
insufficient recruits remain lone hunters. Recruitment runs on a deterministic
20-tick schedule, with stable nearest-distance/ID ordering. The oldest healthy
member leads (energy >=35% and below urgent thirst), with lower ID breaking age
ties; if every member is unhealthy, the oldest living member provides continuity.
Death causes succession; undersized groups dissolve before the next group decision
and can form again on a later recruitment pass. IDs are monotonic and saved.

Membership is changed through the aggregate, never by exposing its mutable list.
The aggregate owns its leader and derived threat/target; Simulation owns aggregate
lifetimes. Animals hold a back-reference; saves replace those references with IDs.
These are aggregate objects rather than a second entity inheritance hierarchy.
Herd refresh and animal decisions share one immutable Perception per scheduled
animal per tick, avoiding duplicate spatial scans. All group decisions are prepared
before individual movement, using the same position/vision observation phase.

Any member's observed predator broadcasts an alarm, so the entire herd's Flee slot
responds. Follower steering combines cohesion toward the leader, neighbor separation
and the leader's previous heading. The leader can choose its own need, migration or
wander target. A pack pools prey sightings, and Hunt uses its shared target. Members
approach different deterministic angular offsets, then close directly inside the
catch radius. A successful catch is consumed once; gain is shared among living,
non-full members within 64 tiles. Per-member energy clamps prevent energy creation;
excess beyond a full member's capacity is lost. Lone wolves use ordinary direct Hunt.

### Ancestry, Mementos and view ownership

LivingThing.getParentId returns 0 for founders; childCount is lifetime offspring,
including dead offspring. Both plants and animals record lineage before BORN. Parent
IDs remain meaningful after removal, without retaining parent object references.

Save version **5** adds need/lineage/aggregate records. Saved state includes every
water destination/retry, thirst and severe-thirst time, SLEEPING/DRINKING state,
existing action/avoidance/migration/RNG memory, stable group/member ordering and next
group identity. Restoration first creates entities, then reconstructs aggregates
through the guarded membership API. Shared threat/target, per-tick perception and
shoreline caches are derived again before the next decision. No extra RNG is consumed.
Older saves get empty lineage/groups, zero thirst and a dehydration counter; their
built-in behavior profiles gain the new slots while existing Wander/Migrate memory
and random streams are retained. Historical pre-12D balance rules are not emulated.

Desktop forwards immutable published records to the animated renderer. Drink/sleep
poses and icons read those state records; view timers never update physiology.
The inspector uses the existing snapshot-owned presentation copy for thirst, group
ID/size, pack role and lineage. Stats includes dehydration deaths. V's debug drawing
reads immutable GroupData/EntityData and cannot influence membership or vision.

### Validation

Focused tests cover cached exact shore lookup, thirst/desert/drought/camel differences,
quenching on valid land, dehydration with replenished energy, sleeping/night/waking,
nocturnal rest, succession/shared fleeing, flank points/kill sharing, actual priority
ordering and runtime swapping, group recruitment, ancestry, active drinking and
sleep/group JSON continuation, and version-4 migration preserving Wander state.
View tests cover distinct generated poses and immutable published sleep state.
The existing navigation-only regression explicitly excludes sleep from its ordered
profile; deliberate rest must not masquerade as blocked navigation. The dense
5,000-animal test also disables sleep to preserve its active-movement workload.
An initial duplicate group/individual perception scan measured 62.584ms there;
sharing observations reduced the same test to 40.460ms on the focused run, under
its unchanged 50ms limit. The full-world ten-minute test retains the 40ms average
budget and prints all species each minute and every animal state at minute 10.
Final whole-suite results and the balance table are recorded in
[POPULATION_12D.md](docs/POPULATION_12D.md).

Final `./gradlew build`: **155 tests passed**, no failures/errors/skips. Seed 42
retained all ten species through ten simulated minutes with no cap violation.
Initial population: **7,587**; final: **10,500** (2,500 animals, 8,000 plants).
Whole-world tick timing: **17.470ms average / 122.709ms max**, under the 40ms
average budget. The full-suite dense 5,000-active-animal result was **47.660ms**
average (its existing 50ms limit); focused-run timing was 40.460ms. These are
machine/JVM-dependent observations, not maximum-latency guarantees. Minute-10
states: Wandering 2,243; Fleeing 53; Hunting 121; Eating 1; Resting 0; Drinking 21;
Sleeping 61; Dead 0 (dead entities are removed). Full data: POPULATION_12D.md.

A hidden LWJGL3 smoke check used isolated paused fixtures, prepared through the
simulation command queue, to display DRINKING/SLEEPING, drop/zzz icons, thirst and
pack leader fields. It checked V rendering, 960x640 / 1.5x essential Stats including
Dehydration without scrolling, no GL errors, and joined worker shutdown. Sleep
icons anchor to the lying pose; leader links remain visible when just one endpoint
is on screen. No libGDX import appears in core, and `git diff --check` passes.

## Milestone 12E: carrion, scavenging and seasons

| Class / source | OOP concept | Pattern / responsibility |
| --- | --- | --- |
| [Carcass](core/src/main/java/com/ecosphere/entity/Carcass.java) | Encapsulation, interfaces | Edible domain entity with guarded finite energy and a decay timer. It is not a LivingThing. |
| [CarcassSystem](core/src/main/java/com/ecosphere/sim/CarcassSystem.java) | Composition | Owns capped bodies, separate IDs, nearest-carrion lookup and temporary nutrient patches. |
| [ScavengeBehavior](core/src/main/java/com/ecosphere/behavior/ScavengeBehavior.java) | Interfaces | Strategy pursues and consumes carrion after live-food attempts. |
| [Vulture](core/src/main/java/com/ecosphere/species/Vulture.java) | Inheritance, polymorphism | Predator specialization with no live prey, wide vision and flight traversal overriding terrain restrictions. |
| [Season](core/src/main/java/com/ecosphere/sim/Season.java) | Abstraction | Spring/summer/autumn/winter State vocabulary. |
| [SeasonSystem](core/src/main/java/com/ecosphere/sim/SeasonSystem.java) | Encapsulation | Derives the current State from simulation time; no extra RNG or mutable phase. |
| [SeasonEffects](core/src/main/java/com/ecosphere/sim/SeasonEffects.java) | Immutable configuration | Cached seasonal modifiers and named carcass/nutrient balance settings. |
| [SaveData ecological records](core/src/main/java/com/ecosphere/sim/SaveData.java) | Immutability | EcologyData, CarcassData and NutrientData preserve all causal carrion state. |
| [EcologyRenderer](view/src/main/java/com/ecosphere/view/EcologyRenderer.java) | Composition | Reads immutable records to draw fading bones and subtle seasonal tint, never live owner objects. |

### Carrion and nutrients

Simulation binds a death callback to every owned Animal, including restored animals.
Every DeathCause, including manual removal, creates a carcass exactly once at death.
This happens before DIED cleanup, so a successful hunter consumes the newly created
Edible body and shares that same finite energy through Pack.shareMeal. A second
hunter cannot consume the dead prey again. Standalone unit-test animals without a
world service retain their isolated Edible contract. Carcass energy is current body
size times 30; life is 150 decay seconds. Seeded terrain temperature speeds decay,
with an additional summer multiplier. Consumed carcasses disappear on cleanup;
rotted bodies leave a 120-second nutrient patch within 12 tiles. Active rotting
bodies also enrich nearby grass by 20% of base growth. Nutrients do not override
winter, snow or drought growth suppression, and do not fertilize trees/shrubs.
Bodies and nutrient patches each cap at 256, evicting the oldest entry on overflow.

Carcasses have a separate monotonic ID namespace and collection, so living-species
counts/caps and ancestry remain unchanged. The capped carrion search scans at most
256 bodies rather than all living entities. Vultures use wide 160-tile vision,
only carrion, and flight that permits ocean/mountain traversal while retaining
world bounds. Existing predators prefer live food, then scavenge if hungry.
The ordered Composite profile is now Flee > Urgent Drink > Food > Scavenge > Drink
> Sleep > Social > Migrate > Wander. Herbivores' scavenging slot is inapplicable.
The species factory, initial density table, atlas fallback, spawn colors and graph
legend include Vulture. No type-dispatch chain was added to movement.

### Seasonal State and persistence

A season lasts three 120-second simulation days (360 seconds), configurable in
SeasonEffects. The twenty-minute run spans all four States: Spring 0–359s, Summer
360–719s, Autumn 720–1079s, Winter from 1080s. Spring increases growth/birth chance;
summer increases thirst/decay; autumn doubles tree seed attempts and raises the
hunger threshold so animals maintain higher energy reserves. Winter stops grass
growth/reproduction, raises energy drain, lowers birth chance, and converts natural
clear regional weather to snow on additional non-ocean/non-desert biomes. Explicit
forced weather and disaster overrides retain precedence. All modifiers compose
with existing regional weather without consuming RNG. Optional hibernation was
not introduced.

Save version 6 stores carcass identities/energy/decay, nutrient positions/lifetimes
and the next carcass ID. Season is an exact function of the already saved clock,
so no redundant mutable phase can drift. Version-5 migration adds empty ecology,
missing Vulture counters/history entries and the Scavenge slot in built-in profiles;
existing behavior RNG/waypoint state is retained. Older migrations continue first.
Derived searches and visual state are not persisted. Current-version replay is
verified across the Spring/Summer boundary with an active carcass.

Desktop passes EcologyData snapshots to EcologyRenderer. Carcasses use generated
ivory bones fading by decay lifetime, vultures use distinct generated wing frames.
A low-alpha green/warm/orange/white overlay indicates Spring/Summer/Autumn/Winter.
The top bar and Stats show season; Stats also shows carcass count. PopulationGraph
reconstructs labeled season-change markers from saved simulation time alongside
its existing disaster markers. UI/rendering never advance seasons or decay.

Tests cover death/decay/caps, carrion consumption, flight, real nutrient growth,
nutrient Mementos, exact seasonal boundaries, winter growth suppression, forced
weather precedence, ordered priorities and ecological JSON continuation. Existing
seed replay, pack sharing, full save/load and threading tests also run. The headless
balance regression now runs 24,000 ticks, checking every species/cap at each minute
and carcass capacity; report: [POPULATION_12E.md](docs/POPULATION_12E.md).

Final validation: `./gradlew build` passed **162 tests**, zero failures/errors/skips.
The 24,000-tick seed-42 run covered all four seasons with no extinction or cap
violation: **33.284ms average / 152.305ms maximum** (40ms average budget), ending
with **8,762 living entities and 57 carcasses**. Carcasses stayed within 256.
These measurements exclude rendering/publication, include test observers and
JVM/GC/host effects, and are not maximum-latency guarantees. Exact minute data is
in POPULATION_12E.md. A real hidden LWJGL3 fixture verified a vulture and generated
bones from immutable snapshots, winter tint, season in the top bar and labeled
Autumn/Winter graph markers, with no GL errors and normal joined shutdown.
`core/src` contains no libGDX imports; `git diff --check` passed.

## Save/load crash repair (no new features)

The reproduced failure was `Animal.restoreAnimal` rejecting "Invalid drinking
location". Finishing a drink reduces thirst to zero and clears the water target;
the state can remain DRINKING until the next decision. That is a valid end-of-tick
Memento, used by both disk saves and render snapshots. Restore now retains that
zero-thirst state exactly. A positive-thirst DRINKING state without a destination
falls back to WANDERING. This changes restoration only, not simulation decisions.

| Class / source | OOP concept | Pattern / responsibility |
| --- | --- | --- |
| [SaveService](core/src/main/java/com/ecosphere/sim/SaveService.java) | Encapsulation | Memento caretaker normalizes missing/null optional records before sequential v1→v2→v3→v4→v5→v6 migrations. Unknown versions, malformed required data and corrupt random streams remain clear errors. |
| [Animal](core/src/main/java/com/ecosphere/entity/Animal.java), [LivingThing](core/src/main/java/com/ecosphere/entity/LivingThing.java) | Inheritance, guarded encapsulation | Restore safe optional defaults and validate saved references without invoking updates or consuming the simulation RNG. |
| [SocialSystem](core/src/main/java/com/ecosphere/sim/SocialSystem.java) | Aggregate encapsulation | Discards absent/invalid groups and members; surviving members elect a valid leader. Historical allocated parent identities remain valid after the parent dies. |
| [CarcassSystem](core/src/main/java/com/ecosphere/sim/CarcassSystem.java) | Aggregate encapsulation | Missing ecological state restores as an empty aggregate. |
| [EcoSphereApplication.WorldBundle](desktop/src/main/java/com/ecosphere/desktop/EcoSphereApplication.java) | Composition, encapsulation | Stages the restored world, immutable presentation copy and graphics before committing replacement. Validation failures dispose the candidate, retain the current world and display `Load failed: <reason>`. |

Missing needs, cooldowns, lineage, action state, steering, behavior/navigation
memory, social/ecological state and LOD receive deterministic defaults. Actual
non-null invalid lifecycle values remain corruption errors. Live food targets that no longer resolve are cleared. Parent references and
navigation memory must refer to allocated-ID history: remembered deceased targets
are valid causal state and are preserved, while never-allocated IDs are cleared. Failed restores do not advance the active clock. Current complete v6
Mementos retain their saved state and independent random streams exactly.

Worker load errors and render-thread revalidation errors share the visible error
boundary. Successful messages appear only after installation. Startup slot metadata
is protected too; the launcher does not automatically load a slot. Failed candidates
never stop the existing worker; successful replacements join it before disposing its
resources. Render snapshot restore errors are caught so they cannot exit the app.

[SaveCompatibilityTest](core/src/test/java/com/ecosphere/sim/SaveCompatibilityTest.java)
covers all five legacy versions, missing/null/partial optional records, direct
snapshot defaults, dangling group/target/lineage references, corrupt entities,
continued execution after a rejected queued load, exact resumed replay, and the
precise drinking-completion tick. The compatibility suite includes 13 focused regressions. Presentation
snapshots retain allocated historical IDs so deceased parents are not incorrectly
discarded as dangling. Before the repair, the legacy/optional regression
suite failed, and reinstating the old drinking guard reproduced its exact exception.
A real LWJGL3 render-loop check verified corrupt startup metadata, errors at both
load stages, the on-screen message, ongoing old-world ticks, successful replacement
and joined shutdown. No libGDX imports were added to core.

Final repair validation: `./gradlew build` passed **175 tests**, zero failures,
errors or skipped tests, including all 13 compatibility regressions and the
existing full-state/random-command replay tests. The LWJGL3 recovery check also
passed against the final restore code. `git diff --check` passed.

## Milestone 12F: balance and performance

### Diagnosis and balance

The seed-42 baseline was reproduced with a death-event CSV and Java Flight
Recorder. Between 900 and 960 seconds, rabbits changed from 1,006 to 270:
19 births minus 752 OLD_AGE deaths minus 3 STARVATION deaths. Of the old-age
deaths, 644 surviving founders died together at 900.05s; another 108 rabbits
born early in the run reached the same 900-second lifespan during that minute.
No disaster was triggered, and the season stayed Autumn throughout. This was a
synchronized-founder initialization artifact, rather than a weather or disaster
kill. The lifecycle's fixed maximum-age rule itself was functioning correctly.
The event evidence is in [12F_RABBIT_EVENTS.csv](docs/12F_RABBIT_EVENTS.csv).

Founders now start with seeded ages at 10–75% of their species' lifespan,
80–98% energy, and distributed reproduction cooldowns. Newborns and manual spawn
retain their existing lifecycle contracts. Initial targets are 1,600 animals and
2,600 plants, with lower per-biome densities and adjusted species proportions.
Rabbit lifespan, birth chances, energy thresholds, local crowding, plant spreading,
predator speeds/catch chances and feeding thresholds are tuned together. Seasonal
growth suppression and the four-season schedule still apply. Grass has a larger
local competition radius and can spread beyond its immediate parent clump;
food availability limits grazers, which in turn feed predators and scavengers.
There is no scripted population floor, replenishment or clock-driven kill.

Species hard caps are reduced. The outer budgets (4,000 animals, 6,000 plants)
are deliberately above the sum of the species limits, so they cannot impose the
old shared plateau at 2,500 animals. Both the per-species and outer caps are
safety guards; the regression measures every tick's time at each species cap.

### Profile-driven implementation

| Class / source | OOP concept | Pattern / performance responsibility |
| --- | --- | --- |
| [PopulationConfig](core/src/main/java/com/ecosphere/sim/PopulationConfig.java), [SpeciesConfig](core/src/main/java/com/ecosphere/species/SpeciesConfig.java) | Encapsulated configuration | Regional initialization, birth/food/predation parameters, safety limits and fixed warm-up budgets. |
| [WorldPopulator](core/src/main/java/com/ecosphere/sim/WorldPopulator.java), [LivingThing](core/src/main/java/com/ecosphere/entity/LivingThing.java) | Composition, guarded encapsulation | Initialize founder ages/energy/cooldowns without calling lifecycle updates. |
| [SpatialGrid](core/src/main/java/com/ecosphere/world/SpatialGrid.java) | Encapsulation | A direct bucket table with per-row occupancy masks skips empty world cells. Sparse hashing remains for arbitrary coordinates. Membership records are reused on movement; insertion-ordered array lists support allocation-free indexed bucket scans. |
| [TerrainSurface](core/src/main/java/com/ecosphere/world/TerrainSurface.java) | Abstraction, immutable values | Exact elevation-only water/land/mountain projection; movement and shoreline checks skip climate layers. |
| [SimplexNoise](core/src/main/java/com/ecosphere/gen/SimplexNoise.java) | Encapsulation, interface implementation | Integral cell indexing avoids floating-point remainder in the normal world range, retaining the original fallback for wide coordinates. A pre-optimization binary fingerprint checks exact results. |
| [TerrainGenerator.TileCache](core/src/main/java/com/ecosphere/gen/TerrainGenerator.java) | Encapsulation, immutable values | Bounded direct-map memoization for standard seeded terrain, with thread-confined keys/tiles; cache collisions and cache warmth cannot alter terrain. |
| [Perception](core/src/main/java/com/ecosphere/behavior/Perception.java), [Animal](core/src/main/java/com/ecosphere/entity/Animal.java) | Composition, Strategy input | Reuse per-animal candidate/threat/food/peer buffers and expose read-only views. Refresh every scheduled decision before movement. |
| [CarcassSystem](core/src/main/java/com/ecosphere/sim/CarcassSystem.java), [PriorityBehavior](core/src/main/java/com/ecosphere/behavior/PriorityBehavior.java) | Aggregate ownership, polymorphism | Indexed loops avoid transient stream/comparator/iterator objects. Carrion lookup preserves radius inclusion and distance/ID ties. |
| [SocialSystem](core/src/main/java/com/ecosphere/sim/SocialSystem.java), [Herd](core/src/main/java/com/ecosphere/entity/Herd.java) | Aggregate encapsulation | Recruitment uses id modulo tick phase instead of one batch; leader election uses direct loops and stable age/ID ties. |
| [WaterLookup](core/src/main/java/com/ecosphere/world/WaterLookup.java) | Encapsulation, derived cache | Warm eight exact shoreline chunks per tick, starting near founders and then covering the remaining world. Cold synchronous fallback retains exact search results. |
| [Simulation](core/src/main/java/com/ecosphere/sim/Simulation.java) | Composition, Template Method clients | Environmental getters remain current every tick; plant growth retains its deterministic cadence and moving grid membership is updated incrementally. An isolated, independent-RNG scratch world primes hot code once during initialization. |

The old spatial-key conditional combined a boxed Long and primitive long. Java unboxed
then reboxed the cached key on every lookup. JFR attributed about 50.6GB of weighted
allocation samples to that path across the reproduced run. Weather's packed-key
map, freshly allocated perceptions and copied social lists added further pressure.
Repeated terrain/shoreline sampling and hash-bucket queries dominated CPU samples.
The reproduced worst tick was 210.38ms, with no births/deaths and only 4ms of GC;
the maximum recorded GC pause was 8.91ms. The worst three ticks were away from
season boundaries and had no births/deaths. Mass carcass creation was therefore
not the explanation for those observed peaks. The earlier historical 152ms tick
had no retained trace; the reproduced profile, rather than that unrecorded sample,
provides the causal evidence for these optimizations.

Memoization is bounded and thread-confined. Search queues, occupancy masks,
perception buffers and warm-up progress are derived, not saved state. All decisions
still use fixed steps, seeded random streams and stable ordering; profiling time
never feeds back into decisions. Startup kernel preparation uses a separate world
and RNG and restores the caller's WorldClock. HotSpot compiler workers are bounded to two in the desktop launcher and core tests
to reduce background compiler contention. A small initial shoreline prefix is
prepared during initialization, with the remainder budgeted across ticks.
Initialization time is reported
separately; all 24,000 real-world ticks, including the first, are measured.
The seeded scratch world advances 512 ticks using its own random stream; the real
world primes 128 shoreline chunks before starting. Its 262,144-slot terrain memo
can hold a partial elevation result and complete the climate layers only when
needed. The scheduled timestep is computed once per entity per tick and reused
through the unchanged movement/lifecycle phases.

Save format remains v6. Founder age/energy/cooldowns already exist in the Memento;
no extra causal cache state is required. Valid older worlds above reduced limits
can still load up to their historical limits, with further births/spawns blocked
until they fall below the new caps. Complete state/random-command replay and the
save/load crash regressions continue to run.

The two-seed 24,000-tick regressions check every species for extinction/cap use,
animal totals throughout the run, all four seasons, carcass limits and average/max
latency. They emit per-minute populations plus occupied-biome tables at minutes
0, 5, 10, 15 and 20. Results and measurement conditions are consolidated in
[POPULATION_12F.md](docs/POPULATION_12F.md). Additional tests cover spatial-index
masks versus brute force, scratch-buffer refresh, concurrent/evicted terrain
cache reads, shoreline warm-up equivalence, founder replay and older over-cap saves.

The long checks run in `:core:populationBalanceTest`, a fresh 768MiB JVM with two
compiler workers, and remain a dependency of `check`/`build`. This isolates their
wall-clock measurements from unrelated test fixtures' heap/compiler history.
The strict 30ms average and 60ms maximum assertions still cover all 24,000 ticks
per seed; initialization and its isolated scratch world are reported separately.

Final validation: `./gradlew build` passed **188 tests**, zero failures, errors or
skips. The two twenty-minute runs measured **5.034/24.110ms** average/maximum for
seed 42 and **8.560/44.999ms** for seed 7. All eleven species survived, with zero
time at species caps. Table checks reconciled every species across all 80 biome
rows with the 42 minute samples. Deterministic state/event history, save/load
continuation, compatibility and the core libGDX scan passed. The history regression
primes the isolated JVM before balance measurements; a separate cold-process check
reported 10.13s initialization and 16.180/37.938ms over its first 1,200 real ticks.

## Pre-12B presentation restoration

`git log --all`, `git reflog` and `git show` identify `5cb0d01` (Milestone 12A) as
the last committed state before 12B. There is no 12B commit: presentation work and
12C–12F are mixed in the working tree. The restoration compares those files with
that exact revision and selectively reapplies later presentation consumers.
The current presentation sources were backed up before editing; hashes were
recorded for all 132 non-build core files. No core source, test or build file is
part of this restoration.

| Source | OOP concept | Restored responsibility and retained additions |
| --- | --- | --- |
| [GameUi](ui/src/main/java/com/ecosphere/ui/GameUi.java) | Composition and encapsulation | Original upper-left Inspector, lower-left Controls, upper-right Stats, lower-center graph and status label. TAB toggles Controls only; panels and graph can coexist. Removes sidebar, top bar, UI scale and hover tooltip. UI-first gesture capture is retained. |
| [ControlPanel](ui/src/main/java/com/ecosphere/ui/ControlPanel.java) | Command clients through composition | Restores all pause/speed/map tools, weather override, Drought/Blizzard/Wildfire/Meteor/Plague and Save/Load/New World sections in the original scroll area. Both species selectors include all eleven species with their current colors. |
| [InspectorPanel](ui/src/main/java/com/ecosphere/ui/InspectorPanel.java) | Read-only snapshot projection | Original 250x300 bounds and Follow control; its body scrolls so thirst, sleeping/drinking state, herd ID/size, pack role and ancestry remain accessible. |
| [StatsPanel](ui/src/main/java/com/ecosphere/ui/StatsPanel.java) | Observer data consumer | Restores the original scrolling statistics panel. Enum iteration retains every species and death cause, including dehydration; season, carcasses, weather, disasters, births and time/day remain. |
| [PopulationGraph](ui/src/main/java/com/ecosphere/ui/PopulationGraph.java), [PopulationGraphModel](ui/src/main/java/com/ecosphere/ui/PopulationGraphModel.java) | Observer and immutable projection | Restores up-to-600x228 bounds at the original lower-center location. Keeps separate Animals/Plants maxima, linear/log mode, all eleven legend entries across the groups, disaster and season markers. |
| [CameraController](view/src/main/java/com/ecosphere/view/CameraController.java), [CameraSettings](view/src/main/java/com/ecosphere/view/CameraSettings.java) | Encapsulation of view input | CameraController matches the historical source: viewport height 180, initial zoom 1, limits 0.25–2, wheel factor 1.15. Original acceleration 1440, damping 12 and zoom easing 12 are unchanged. Cursor anchoring, drag and world/cache clamping remain. |
| [VisualSettings](view/src/main/java/com/ecosphere/view/VisualSettings.java), [AnimatedEntityRenderer](view/src/main/java/com/ecosphere/view/AnimatedEntityRenderer.java) | Encapsulation and composition | Uses unmodified species sizes (1x), no 12B outline passes, dots from zoom 1.4 with a two-pixel minimum. Keeps later snapshot handoff, social debug links, new species, sleep/drink poses/icons, baby scaling and death presentation. |
| [DecorationLayer](view/src/main/java/com/ecosphere/view/DecorationLayer.java), [Minimap](view/src/main/java/com/ecosphere/view/Minimap.java) | Resource ownership and encapsulation | Removes decorative-tree outline passes; restores 200px minimap size, keeping background generation/placeholder, camera navigation and snapshot population dots on B. |
| [EcoSphereApplication](desktop/src/main/java/com/ecosphere/desktop/EcoSphereApplication.java) | Composition and Producer-Consumer | Normal camera returns to world center. Demo restores (2048,1984) and an open graph with C tour. Atomic candidate installation, queued commands, load-error boundaries, on-screen messages, seasonal/carcass renderer and joined worker shutdown remain. |

At 1280x720 the original bounds are Inspector `(12,372,250,300)`, Controls
`(12,92,250,268)`, Stats `(1034,380,234,292)`, graph `(278,16,600,228)`. Original
resize formulas keep panels and graph clear of the 200px minimap at 960x640 too.
Controls/Inspector/Stats scroll rather than hiding the later fields. H documents
TAB, G, B, V and the original F3 quality control; tick/snapshot/FPS diagnostics are
in the original status label. There is no UI-scale dropdown or F12 debug toggle.

Save format, deterministic streams, balance, LOD schedules, habitats, migration,
needs, groups, ecology, seasons and performance changes in core remain untouched.
SaveLoadPanel retains the original widget sizing while application/core load-error
handling remains in place. Shared species swatches, the generated extended atlas,
season tint and carcass sprites are retained. Previous 12B screenshots document
the historical layout and are not current reference images.

Verification: the changed view/UI suites reran successfully (32 view and 6 UI
tests), and `./gradlew build` passed with all 188 test results passing and zero
failures/errors/skips. Core's 150 existing checks, including the two-seed balance
regressions, remained up-to-date because all 132 non-build core files matched their
pre-restoration SHA256 hashes. Every existing view/UI test file remains; the 12B
default-camera regression now asserts the restored viewport and zoom limits.
`git diff --check` and the core libGDX scan passed.

Real hidden-window LWJGL3 checks verified selection, follow, pause/speed buttons,
spawn/remove, captured UI drags and minimap clearance at 1280x720 and 960x640.
A rendered restoration check verified exact historical panel bounds, simultaneous
graph/Controls visibility, all eleven spawn/plague options, the later Inspector
and Stats fields, all disaster/save/new-world buttons, both graph groups and modal
help. The demo check confirmed seed 42, 1x speed, original position/open graph and
C tour start/stop. Load recovery checks confirmed corrupt startup metadata and
worker/render-stage load failures keep the old world running, show the error,
and permit a later successful replacement with joined shutdown. No GL errors
occurred. Local review images are `build/ui-rollback/restored-panels.png` and
`build/demo-11.png`; these are verification artifacts, not runtime assets.
