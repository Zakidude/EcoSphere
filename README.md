# EcoSphere

Milestones 1–9A: Java 21 / libGDX setup, deterministic terrain, a chunked map viewer,
smooth camera controls, a minimap, a spatially indexed population cycle, animated creatures, a Scene2D interface, and detailed terrain/day-night visuals.

Requires a JDK 21 installation and a desktop with OpenGL support. The Gradle wrapper
fetches Gradle and dependencies on the first build.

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
