# EcoSphere

Milestones 1–4: Java 21 / libGDX setup, deterministic terrain, a chunked map viewer,
smooth camera controls, and a minimap.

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

Simulation, entities, and additional UI are left for later milestones.
