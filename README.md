# EcoSphere

Milestones 1–12A: Java 21 / libGDX setup, deterministic terrain, a chunked map viewer,
smooth camera controls, a minimap, a spatially indexed population cycle, animated creatures, a Scene2D interface, detailed terrain/day-night visuals, regional weather, disaster controls, and deterministic save/load.

Requires a JDK 21 installation and a desktop with OpenGL support. The Gradle wrapper
fetches Gradle and dependencies on the first build.

## Features and demonstration

- Eight procedural biomes across a 4096x4096 world, streamed chunk textures and minimap.
- Six species with hunger, feeding, reproduction, aging and animated presentation.
- Regional weather, five disaster commands and clock-driven lighting.
- Inspection/follow, population graph, spawn/remove tools and three save slots.
- A dedicated simulation worker, immutable handoff and optional deterministic LOD.
- Generated art and UI; no external art pack is needed to run the project.

Launch the presentation preset from the project root:

```powershell
.\gradlew.bat :desktop:run --args="--demo"
```

On macOS/Linux: `./gradlew :desktop:run --args="--demo"`.
Demo mode starts seed 42 at tile (2048,1984), speed 1x, with the graph open. Press
**C** to start/stop a gentle looping camera tour; it starts off so inspection is
immediately usable. Stop the tour before manual navigation or following. The tour
continues while the simulation is paused. Leave LOD off for camera-independent replay.
G toggles the graph, H lists keys, and N/F3 compare lighting and quality.

See [the five-minute script](docs/DEMO_SCRIPT.md), [viewer Q&A](docs/QA.md), and
[the source-linked OOP/pattern guide](DESIGN.md#final-presentation-guide-milestone-11).
UML: [entities](docs/uml-entities.md), [strategies](docs/uml-behaviors.md),
[events](docs/uml-simulation-events.md), [threading](docs/uml-threading.md).

## Taking screenshots

1. Launch demo mode at 1280x720 and wait until terrain and minimap finish loading.
2. Press C for a tour shot, then C to hold the camera. Press SPACE and confirm PAUSED
   to freeze biology; weather cosmetics may continue. G/TAB hide or show panels.
3. Capture the app with **Win+Shift+S** on Windows or your OS screenshot tool. Save
   PNGs under `docs/screenshots/` (create that folder locally). Suggested names:
   `world.png`, `inspector.png`, `population.png`, and `weather.png`.
4. For inspection, select an animal and zoom in; for population, show G; for weather,
   scroll Controls and force Rain/Storm. Return to Auto after the shot. Use New World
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
The launcher opens a 1280x720 map window with seed 42, centered at tile (2048,2048).
Use WASD or arrow keys to pan with acceleration and damping, and the mouse wheel
to zoom smoothly toward the cursor (normally 0.25..2.0). Right- or middle-drag pans
directly. Press M to toggle the minimap; click or drag on it to navigate the world.
The 200x200 minimap samples the world once in a background thread and shows
`Generating...` until ready. Its rectangle marks the current camera view.
The camera stays inside the 4096x4096 world. The title shows FPS; the debug overlay
shows seed, camera tile position, loaded chunks, and visible/drawn chunks.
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

The simulation starts with 539 entities placed in suitable habitats near the map
center: 400 grass, 60 trees, 40 rabbits, 25 deer, 6 wolves, and 8 foxes. Generated animated sprites indicate species and size, with shadows, state icons,
and baby growth. At distant zoom levels sprites become colored dots. Animals age, spend energy, seek food when hungry, and reproduce when mature and
well-fed; plants grow energy and spread within density and population limits. Animals wander, herbivores flee predators, and hungry predators chase and attempt seeded catches. Babies grow into adult stats.
Movement stays inside the world and avoids ocean and mountain tiles; plants stay still.
Rendering interpolates simulation positions for smooth movement.

SPACE pauses/resumes the simulation; [ and ] halve/double speed (0.125x–64x).
The debug overlay shows counts and speed. The simulation runs at 20 fixed steps
per simulated second, independent of rendering. Camera controls still work paused.

Eating, reproduction, death causes, species caps, and population events/history are
implemented. The overlay shows births (including the initial population) and deaths
by cause. The Scene2D UI includes inspection/follow, a live population graph, controls, stats,
and guarded spawn/remove tools.
The debug overlay also reports total entities and average simulation tick time.

The seed-42 balance regression simulates ten minutes headlessly and prints counts
every minute. Run it alone with:

```powershell
.\gradlew.bat :core:test --tests "*PopulationCycleTest" --rerun-tasks
```

See DESIGN.md for the verified population table and all SpeciesConfig settings.

## Creature artwork and effects

T toggles head icons and drop shadows. Creatures face their movement direction;
state animations show walking, running, eating, resting, and death. Death poses
are retained only in view and fade after playback, without delaying core removal.

The game works entirely with generated placeholder artwork. To replace it, put a
TexturePacker `creatures.atlas` and its referenced PNG pages in
`view/src/main/resources/sprites/`. Name indexed regions `rabbit/walk`, `deer/run`,
`wolf/eat`, `fox/idle`, etc. and `species/death`. Missing animations fall back
individually. Optional `duration: 180` metadata on index 0 sets milliseconds per
frame; frame counts come from the atlas. Keep frames right-facing, untrimmed and
unrotated, with consistent feet alignment. See DESIGN.md for the full contract.

## Interface

- Left-click an entity in Select mode to inspect it; Esc or empty ground deselects.
- F toggles camera follow. Dead or removed selections clear automatically.
- G toggles the species population graph (last ten simulation minutes).
- TAB toggles controls: pause/play, speed presets, species selection, and map tools.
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

Open Controls with TAB and **scroll inside the panel** for weather/disaster controls:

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
on first save. Scroll inside **TAB Controls** to **Save / Load**: choose one of three
slots, then click Save or Load. Rows show local save date/time and simulation seconds;
missing/invalid slots are labeled. F5/F9 always use slot 1.

Messages show success or errors. Missing, corrupt or unsupported-version files leave
the current world running. A failed save preserves the previous file. Loading restores
time, pause, speed, entities, exact behavior/action/cooldown state, weather, active
disasters, counters/history and all simulation random streams. Terrain is regenerated
from its seed. Camera, selection, corpse animation and cosmetic particles reset;
visual quality/lighting preferences stay. Format version 3 supports built-in species
and strategies. Parent/offspring lineage remains untracked. DESIGN.md documents the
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
