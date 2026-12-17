# EcoSphere

Milestones 1–12F: Java 21 / libGDX setup, deterministic terrain, a chunked map viewer,
smooth camera controls, a minimap, a spatially indexed population cycle, animated creatures, a Scene2D interface, detailed terrain/day-night visuals, regional weather, disaster controls, and deterministic save/load.

Requires a JDK 21 installation and a desktop with OpenGL support. The Gradle wrapper
fetches Gradle and dependencies on the first build.

## Features and demonstration

- Eight procedural biomes across a 4096x4096 world, streamed chunk textures and minimap.
- Eleven species distributed across the whole world by biome, with hunger, migration, feeding, reproduction, aging and animated presentation.
- Regional weather, five disaster commands and clock-driven lighting.
- Animated sprites, inspection/follow, the original multi-panel interface, grouped population charts, spawn/remove tools and three save slots.
- A dedicated simulation worker, immutable handoff and optional deterministic LOD.
- Generated art and UI; no external art pack is needed to run the project.

Launch the presentation preset from the project root:

```powershell
.\gradlew.bat :desktop:run --args="--demo"
```

On macOS/Linux: `./gradlew :desktop:run --args="--demo"`.
Demo mode starts seed 42 at speed 1x, camera position (2048, 1984), with the graph open.
Inspector, Controls and Stats are visible at startup. Normal mode starts at the map
center with the graph hidden. Press
**C** to start/stop a gentle looping camera tour; it starts off so inspection is
immediately usable. Stop the tour before manual navigation or following. The tour
continues while the simulation is paused. Leave LOD off for camera-independent replay.
G toggles the graph, H lists keys, and N/F3 compare lighting and quality.

For a brief explanation of the project, read [the two-page overview](docs/PROJECT_OVERVIEW.md)
([PDF](docs/EcoSphere_Project_Overview.pdf), [Word](docs/EcoSphere_Project_Overview.docx)).
It explains the ecosystem, modules, and OOP concepts with their code locations.

See [the five-minute script](docs/DEMO_SCRIPT.md), [viewer Q&A](docs/QA.md), and
[the source-linked OOP/pattern guide](DESIGN.md#final-presentation-guide-milestone-11).
UML: [entities](docs/uml-entities.md), [strategies](docs/uml-behaviors.md),
[events](docs/uml-simulation-events.md), [threading](docs/uml-threading.md).

## Taking screenshots

1. Launch demo mode at 1280x720 and wait until terrain and minimap finish loading.
2. Press C for a tour shot, then C to hold the camera. Press SPACE and confirm the Controls button says Play
   to freeze biology; weather cosmetics may continue. G/TAB hide or show panels.
3. Capture the app with **Win+Shift+S** on Windows or your OS screenshot tool. Save
   PNGs under `docs/screenshots/` (create that folder locally). Suggested names:
   `world.png`, `inspector.png`, `population.png`, and `weather.png`.
4. For inspection, select an animal and zoom in; for population, show G; for weather,
   scroll Controls to DISASTERS and force Rain/Storm. Return to Auto after the shot. Use New World
   seed 42 before comparing scenes; do not describe different command histories as
   identical simulation runs.
5. Review that text is legible and no loading gaps/dialogs obscure the subject. Add
   real image embeds only after capturing files, for example
   `![Seed-42 world](docs/screenshots/world.png)` in this README. Mermaid files render
   in a Mermaid-capable Markdown viewer; they contain no generated image assets.

Screenshots are optional documentation artifacts, not runtime assets. Milestone 11
added the demo preset, camera tour and docs without simulation changes or bug fixes.

## Build and test

```sh
./gradlew build
```

## Launch

```sh
./gradlew :desktop:run
```

In Windows PowerShell, use `./gradlew.bat build` and `./gradlew.bat :desktop:run`.
The launcher opens a 1280x720 map window with seed 42, centered at (2048, 2048).
The original default zoom is 1, showing 320x180 tiles.
Use WASD or arrow keys to pan with acceleration and damping, and the mouse wheel
to zoom smoothly toward the cursor (0.25..2.0). Right- or middle-drag pans
directly. Press M to toggle the minimap; click or drag on it to navigate the world.
The 200x200 minimap samples the world once in a background thread and shows
`Generating...` until ready. Its rectangle marks the current camera view.
The camera stays inside the 4096x4096 world. The original status line shows seed,
camera position, chunk counts, speed/pause, tick average/maximum, snapshot age and
FPS. Stats shows time/day, weather and season. F3 switches High/Low quality.
At most two new chunks are generated per frame; dark green gaps fill as the queue
drains. The LRU retains at most 512 chunks and releases textures on eviction.

## Modules

- `core`: simulation packages only; no libGDX dependency.
- `view`: libGDX rendering and camera.
- `ui`: libGDX panels, graphs, and controls.
- `desktop`: LWJGL3 application launcher.

## Terrain preview

Generate a 1024x1024 PNG without opening a game window:

```sh
./gradlew :desktop:terrainPreview --args="42"
```

Windows PowerShell:

```powershell
.\gradlew.bat :desktop:terrainPreview --args="42"
```

Omit `--args` to use seed 42. Any signed 64-bit seed is accepted. The output is
`build/terrain-preview.png` in the project root, sampling world coordinates
x=0..1023, y=0..1023. The JUnit coverage test samples a larger 2000x2000 area.

The simulation starts with about 2,000 animals and 5,600 plants spread across
biome-weighted regions of the entire map (see the Milestone 12C report below).
Generated animated sprites indicate species and size, with shadows, state icons,
and baby growth. At distant zoom levels sprites become colored dots. Animals age, spend energy, seek food when hungry, and reproduce when mature and
well-fed; plants grow energy and spread within density and population limits. Animals wander, herbivores flee predators, and hungry predators chase and attempt seeded catches. Babies grow into adult stats.
Movement stays inside the world and avoids ocean; mountain-capable goats can cross
mountains, while other animals avoid them. Plants stay still.
Rendering interpolates simulation positions for smooth movement.

SPACE pauses/resumes the simulation; [ and ] halve/double speed (0.125x–64x).
The Stats panel shows counts; Controls and the status line show speed. The simulation runs at 20 fixed steps
per simulated second, independent of rendering. Camera controls still work paused.

Eating, reproduction, death causes, species caps, and population events/history are
implemented. The Stats panel shows births (including the initial population) and deaths
by cause. The Scene2D UI includes inspection/follow, a live population graph, controls, stats,
and guarded spawn/remove tools.
The Stats panel reports total entities; the status line shows average/maximum tick time.

The seed-42/7 balance regression simulates twenty minutes headlessly and prints
counts every minute. Run it alone with:

```powershell
.\gradlew.bat :core:populationBalanceTest --rerun-tasks
```

See [POPULATION_12C.md](docs/POPULATION_12C.md) for the current per-biome table,
and DESIGN.md for the configuration and validation details.

## Creature artwork and effects

T toggles head icons and drop shadows. Creatures face their movement direction;
state animations show walking, running, eating, resting, and death. Death poses
are retained only in view and fade after playback, without delaying core removal.

The game works entirely with generated placeholder artwork. To replace it, put a
TexturePacker `creatures.atlas` and its referenced PNG pages in
`view/src/main/resources/sprites/`. Name indexed regions `rabbit/walk`, `deer/run`,
`wolf/eat`, `fox/idle`, `camel/walk`, `goat/run`, `polar_bear/eat`, `shrub/idle`, etc. and `species/death`. Missing animations fall back
individually. Optional `duration: 180` metadata on index 0 sets milliseconds per
frame; frame counts come from the atlas. Keep frames right-facing, untrimmed and
unrotated, with consistent feet alignment. See DESIGN.md for the full contract.

## Interface

- Left-click an entity in Select mode to inspect it; Esc or empty ground deselects.
- F toggles camera follow. Dead or removed selections clear automatically.
- G toggles the species population graph (last ten simulation minutes).
- TAB hides/shows Controls. Inspector and Stats are separate panels. Scroll Controls for every weather/disaster button, Save/Load slots and New World.
- Choose a species to activate Spawn, then click the map. Green cursor means valid;
  red means invalid habitat, world bounds, or population cap. Remove deletes the
  nearest entity and records a manual removal. Select returns to inspection.
- H opens complete hotkey help; stats show counts, births, deaths, sim time and day.

The window has a minimum client size of 960x640 to keep panels clear of the minimap.
All UI art and Skin styles are generated; no additional assets are required.

## Terrain visuals and lighting

High quality (default) paints blended terrain at 4x4 pixels per tile on a background
worker, with stable biome detail, water depth/foam/shimmer, and view-only biome props.
Props share the entity depth sort and cast soft shadows following the sun. They have
no effect on habitats, population, collision, food, or selection.

- **N** toggles smooth day/night lighting. Animals stay readable at night; UI and
  minimap keep their normal colors.
- **F3** switches High/Low. Low uses 2x2 pixels per tile, lighter detail, and skips
  water shimmer and decorative props. Texture replacement is asynchronous.

Measured at 1280x720, seed 42, High quality and the 60 FPS cap after streaming:
**60.04 FPS at default zoom 1.0; 60.02 FPS at zoom 2.0**. Low also held about 60 FPS.
See DESIGN.md for the methodology and render-time measurements. Core is unchanged
from the start of Milestone 9A; all new visual settings live in view/VisualSettings.


## Weather and disasters (Milestone 9B)

Natural weather is deterministic for the world seed and simulation time, regional
by biome within 256-tile areas: rain in grassland/forest, snow in tundra/snow,
drought in desert/grassland, with occasional storms. Rain accelerates grass energy
growth; drought stops grass growth/spreading, gradually kills grass and increases
herbivore energy drain. Snow stops grass growth/spreading, slows animals and raises
energy drain. Storms reduce vision. Pause and speed apply to all simulation effects.

Scroll the **Controls** panel to **DISASTERS** for weather/disaster controls:

- Force weather chooses any state globally; Auto restores natural regional weather.
- Drought lasts 60 sim seconds in grassland/desert; Blizzard lasts 45 seconds on land.
- Wildfire and Meteor select a placement tool: left-click the map to trigger it.
  Wildfire spreads for 35 seconds, kills plants and makes animals flee. Meteor kills
  all entities within 24 tiles immediately. The tool then returns to Select.
- Choose a species in the separate plague selector and click Plague to kill a
  seeded 25% sample of that species (rounded to the nearest whole entity).

Disaster weather overrides forced/natural weather until it ends. Commands can be
triggered while paused; instant casualties are reflected immediately. There are no
automatic disasters. These actions permanently affect the current population.

Weather and active disasters appear in Stats; scroll there for all counts and death
causes. G shows the population graph with labeled orange disaster-start lines.
UI/minimap clicks are captured. No new hotkeys are needed; H lists all controls.
Rain/snow, storm flashes, drought tint and fire/smoke fade smoothly. F3 also reduces
the total particle budget from 640 (High) to 240 (Low). Cosmetics continue while
paused without advancing weather transitions, fire damage or simulation time.

The default-weather seed-42 ten-minute survival test passes for every species;
DESIGN.md contains its full minute-by-minute table. At 1280x720, High quality and
default zoom, local capped measurements were **58.82 FPS in heavy rain** and
**59.96 FPS during wildfire** (60 FPS cap; details and p95 timings in DESIGN.md).

## Save, load and new worlds (Milestone 10A)

**F5** quick-saves slot 1; **F9** quick-loads slot 1. Saves are versioned JSON in
`<your home directory>/EcoSphere/saves/slot-1.json` through `slot-3.json`.
On Windows this is normally `C:\Users\<you>\EcoSphere\saves`. The folder is created
on first save. Scroll **Controls** to **SAVE / LOAD**: choose one of three
slots, then click Save or Load. Rows show local save date/time and simulation seconds;
missing/invalid slots are labeled. F5/F9 always use slot 1.

Messages show success or errors. Missing, corrupt or unsupported-version files leave
the current world running. A failed save preserves the previous file. Loading restores
time, pause, speed, entities, exact behavior/action/cooldown state, weather, active
disasters, counters/history and all simulation random streams. Terrain is regenerated
from its seed. Camera, selection, corpse animation and cosmetic particles reset;
visual quality/lighting preferences stay. Format version 6 supports built-in species
and strategies. Parent IDs and lifetime child counts are tracked. DESIGN.md documents the
complete Memento and restoration invariants.

Milestone 10B runs simulation on a dedicated 20 Hz worker. Rendering and UI read
their own copy of immutable published state; all world-edit controls and persistence
actions queue to the worker. Load, New World and exit stop/join the previous worker.
The status line includes tick average/max, snapshot age and render FPS.

**L** toggles simulation LOD, disabled by default. Distant entities update every
fourth tick beyond a 600-tile camera radius. It is deterministic for the same seed
and camera/command sequence; camera-dependent LOD can change outcomes when you move
the camera differently. Disable it for camera-independent replay. Format-3 saves
preserve LOD and navigation recovery memory; format-1/2 saves migrate automatically.

Milestone 12A adds shared obstacle-avoidance steering for every animal behavior,
with valid-land look-ahead, deterministic detour waypoints and temporary blocked-food
ignoring. The 2,000-tick lake/mountain regression improved from 2/2 stuck animals
(38/40 five-second windows) to 0/2 (0/40). See DESIGN.md for the fixture and tests.

The paired 5,000-animal headless profile improved average/worst tick time from
44.669/64.233 ms to 31.251/49.078 ms with LOD disabled. See DESIGN.md for the fixture,
ownership boundaries and checks. Run threading tests with
`.\gradlew.bat :core:test --tests "*SimulationRunnerTest"`.

Below the slots, **New World** accepts a signed 64-bit seed. **Random** fills a seed
without affecting the running simulation; click New World to start it. Load and
New World replace the current world. Invalid seeds display a message. H lists all
controls, including F5/F9. Run persistence tests with
`.\gradlew.bat :core:test --tests "*SaveServiceTest"`.

Build and launch remain:

```powershell
.\gradlew.bat build
.\gradlew.bat :desktop:run
```

## Restored pre-12B presentation

The presentation uses the layout from commit `5cb0d01` (Milestone 12A). There is no
12B commit in this checkout; its presentation edits were uncommitted alongside
12C–12F, so the restoration selectively keeps the later additions.

Inspector is upper-left (250x300px), Controls below it (250x268px), and Stats
upper-right (234x292px). Controls includes all pause/speed/spawn/remove, weather,
disaster, Save/Load and New World controls in its original scroll area. Inspector
and Stats scroll to accommodate the later physiology, group, lineage and ecology
fields. **TAB** toggles Controls; there is no icon sidebar, slim top bar or UI scale
setting. **H** lists the current keys. Tick/snapshot/FPS diagnostics stay in the
original status line; **F3** changes quality only.

**G** toggles the original lower-center graph, up to 600x228px, clear of the 200px
minimap. The **Animals / Plants** and **Linear / Log** toggles remain, with independent
auto-scaled axes, all eleven species, the last ten sim minutes, disaster markers
and season-change markers. Panels and graph can be visible together. Demo mode
starts with the graph open; ordinary launches start with it hidden.

The camera uses its original 180-tile viewport height, zoom 1 initially, limits
0.25–2, wheel factor 1.15, acceleration 1440, damping 12 and zoom easing 12. Species
use their original simulation sizes without a view multiplier or dark outline;
baby scaling remains. At zoom 1.4, sprites become dots at least two pixels wide.
Selection/removal again uses the original nearby-entity lookup and highlight.
The 12B hover tooltip is removed. Color swatches still match the generated sprites.

All 12C–12F species/art, snapshot-only social/physiology displays, minimap dots
(**B**), vision/group links (**V**), season/carcass statistics, loading/generation
feedback, save/load recovery and simulation behavior are preserved. No core file
was changed for this restoration.

## Whole-world population and migration (Milestone 12C)

New worlds populate the entire 4096x4096 map through 64x64 regions and biome-specific
densities in PopulationConfig. Existing animal habitats are preserved. Camel lives
in desert and eats the new Shrub, with reduced drought drain. Goat starts on tundra
or mountain edges and eats sparse tundra grass. PolarBear starts in tundra/snow and
eats Goat or Rabbit. All appear in the factory, colored spawn list, Stats, graph and
generated animation atlas; no external art is required.

Hungry animals with no visible food for a sustained period migrate toward farther
food or a suitable food biome using the existing terrain avoidance. Herbivore
priority is Flee > SeekFood > Migrate > Wander; predator priority is Hunt > Migrate
> Wander. Migration memory and targets survive save/load. Save format **5** loads
older saves by adding missing new-species counters; old worlds are preserved and
are not automatically repopulated. Create a **New World** to see whole-map starts.
Older built-in profiles gain thirst/sleep/social slots while preserving their existing Wander/Migrate memory.

Initial placement targets about 2,000 animals and 5,600 plants. Natural growth and
UI spawning stop at 2,500 animals / 8,000 plants globally, alongside per-species
caps. Plants update on an ID/tick schedule at 2Hz, independent of camera distance;
animals run at 20Hz with optional animal LOD disabled by default. Keep **L** off for
camera-independent replay. **B** toggles snapshot-based minimap population dots:
teal herbivores, coral predators and gold plants; **M** still toggles the map.

See [the complete seed-42 report](docs/POPULATION_12C.md) for counts per species,
per biome, every minute through ten simulated minutes and measured average/max tick
cost. Run `./gradlew build` for the headless survival, cap, deterministic population,
migration, JSON continuation and rendering-model checks. Launch is unchanged:

```powershell
.\gradlew.bat :desktop:run
```

## Thirst, sleep and social behavior (Milestone 12D)

Animals gain thirst over simulation time, faster in desert/drought; camels need
water much less often. Thirsty animals use a shared cached shoreline index, walk to
an adjacent land tile and drink. Severe unrelieved thirst can cause dehydration.
Diurnal species sleep at night; wolves and foxes are nocturnal. Sleep reduces
energy use and vision, with immediate next-tick waking/fleeing near a known threat.
Higher-priority hunger or thirst can override the rest schedule.

Deer, goats and camels form herds; wolves form packs of 3–6 when enough nearby
members are available. The oldest healthy member leads, with deterministic
succession. Herd members share predator alarms and follow using cohesion,
separation and alignment. Wolf packs coordinate approaches from different angles
and share a successful catch's energy with nearby pack members. Lone wolves hunt
normally. The ordered behavior profile is configured in SpeciesConfig and remains
swappable at runtime.

The Inspector panel shows thirst, herd ID/size, pack role, parent ID and lifetime child
count. Stats adds dehydration deaths. Sleeping/drinking animals have generated
poses and zzz/water-drop icons; **T** still toggles icons/shadows. **V** toggles vision
and herd/pack leader links using snapshot data only. **H** lists the updated keys.

Save version **5** includes physiology, active water destinations, lineage and all
herd/pack identities/membership. Older saves migrate without resetting saved
Wander/Migrate random state. New physiological/social rules apply after loading.
The derived shoreline/perception caches are rebuilt, so cache warmth has no effect
on replay. Leave optional animal LOD (**L**) disabled for camera-independent runs.

See [the ten-minute seed-42 population/state/performance report](docs/POPULATION_12D.md)
and [DESIGN.md](DESIGN.md) for aggregate ownership and State/Strategy/Composite roles.
Build and launch from the project root:

```powershell
.\gradlew.bat build
.\gradlew.bat :desktop:run
```

Custom atlas art can now supply `species/drink` and `species/sleep` regions; absent
regions use the generated placeholders. The seed-42 ten-minute run averaged
**17.47ms/tick** (maximum **122.71ms**) and retained all ten species within caps.

## Carcasses, scavenging and seasons (Milestone 12E)

Every animal death leaves an edible carcass. Predators consume the body from a
successful kill, sharing its finite energy with nearby pack members; hungry
predators also scavenge. Vultures are carrion-only flying scavengers with wide
vision, available in the factory, spawn list, graph and generated artwork. They
can cross ocean/mountains. Carcasses decay faster in heat/summer and are capped at
256. Rotting bodies and temporary soil patches boost nearby grass; winter and dry/
frozen weather still prevent growth.

Seasons advance from the simulation clock every **three sim days**. Spring boosts
growth and births, summer increases thirst/decay, autumn favors tree seeds and
feeding reserves, and winter stops grass growth, adds regional snow and increases
energy costs while reducing births. Explicit weather/disaster controls retain
precedence. Optional hibernation is not included. The world has a subtle seasonal
tint; season appears in Stats and as labeled changes on the graph.

Save format **6** preserves carcasses and nutrients, while the restored clock
reconstructs the exact season. Older saves migrate without replacing saved behavior
random streams. See [the twenty-minute seed-42 report](docs/POPULATION_12E.md) for
per-minute counts, seasons, carcass totals and average/worst tick cost.

```powershell
.\gradlew.bat build
.\gradlew.bat :desktop:run
```

Custom atlases can provide `vulture/walk`, `vulture/run`, `vulture/eat`, etc.; missing
art uses the generated wing animation. No external images are required.

## Balance and performance (Milestone 12F)

New worlds seed about 1,600 animals and 2,600 plants across their habitats. Founders
have varied ages and reproduction phases, avoiding a synchronized old-age die-off.
Local food competition, spreading, energy costs and predation control population
changes; reduced species caps serve as safety limits. All four seasons remain active.

Spatial queries use occupied-bucket masks and reusable perception buffers. Terrain
memoization, elevation-only traversal checks and bounded shoreline warm-up reduce
repeated noise work; noise indexing avoids floating-point remainder for normal
world coordinates. Recruitment is distributed deterministically across ticks,
and hot loops reuse perception, bucket and timestep storage. Initialization primes common code
using an isolated scratch world, without advancing the player's world or using its
RNG. The Java 21 HotSpot launch limits background JIT workers to two.
Save format stays v6, with deterministic replay and compatibility for existing
worlds above the newly reduced caps.

See [POPULATION_12F.md](docs/POPULATION_12F.md) for the exact rabbit-crash diagnosis,
event evidence, both seeds' minute tables, biome counts and measured tick timings.
Reproduce the long checks with `./gradlew :core:populationBalanceTest`.
Build with `./gradlew build`; launch with `./gradlew :desktop:run`.
