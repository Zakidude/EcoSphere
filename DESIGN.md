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

Milestone 4 adds smooth camera controls and a whole-world minimap, with no entities or
simulation. Core uses only the Java standard library. Production classes above use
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
- Entities, simulation, and additional panels remain for later milestones.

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
