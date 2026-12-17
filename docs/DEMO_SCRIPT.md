# EcoSphere: five-minute demonstration

Presentation restoration: Inspector and Controls are on the left, Stats on the
right, and the demo graph starts open below the world. TAB toggles Controls;
scroll it for disasters, Save/Load and New World. G toggles the Animals/Plants
chart; tick/snapshot/FPS diagnostics are in the status line. The camera starts at
(2048,1984), zoom 1, with the original 320x180-tile view. Later species, thirst,
herds/packs, lineage, seasons and carcasses remain available in these panels.

Run from the repository root in PowerShell:

```powershell
.\gradlew.bat :desktop:run --args="--demo"
```

Before the audience arrives, open the source tabs linked below in this order. Put
the editor beside the app; do not spend presentation time searching for files.
Wait for terrain and minimap loading to finish. Seed is 42, speed is 1x, graph is
open, tour is initially off. Leave LOD off. Use G to hide the graph temporarily if
it covers an entity you want to inspect. No behavior/state is guaranteed at an exact
wall-clock second: wait for the stated visual cue, and shorten narration if needed.

## 0:00–0:25 — Establish the world

1. Point to seed 42, speed 1x, minimap and graph. Press **C** to start the tour.
2. Say: “The world is generated from a seed. Its simulation runs on a separate fixed
   timestep worker, while the camera and rendering stay responsive.”
3. Point to tick average/max, snapshot age and FPS. Explain that tick measurements
   exclude publication/render costs. Press **C** again to stop before inspecting.

## 0:25–1:15 — Abstraction

1. Press **H**, point to movement/zoom/select controls, then **H** to dismiss help.
   Wheel inward over empty map space; left-click an animal in Select mode. If none
   is visible, show Controls with **TAB** if hidden, select Rabbit in the upper
   species dropdown, click green
   habitat on the map, then choose Select and click the rabbit.
2. Point at species, age and energy in the inspector. Press **F** to follow it.
3. Open [LivingThing.java](../core/src/main/java/com/ecosphere/entity/LivingThing.java),
   `update(double dt)` and `onUpdate`. Then open
   [Animal.java](../core/src/main/java/com/ecosphere/entity/Animal.java), `onUpdate`.
4. Say: “LivingThing defines the lifecycle abstraction. The final update method
   handles shared aging, then delegates the varying work to a subclass hook. The
   renderer needs an entity's observable state rather than its metabolism details.”
5. Point to [FractalNoise.java](../core/src/main/java/com/ecosphere/gen/FractalNoise.java):
   “Terrain also uses an abstraction: a decorator wraps a noise source without
   changing the sampling interface.” Press **F** again to stop following.

## 1:15–2:05 — Inheritance

1. Press **TAB** if Controls is hidden. In the top species dropdown choose **Deer**,
   click a green cursor location, then choose **Rabbit** and click nearby. Spawn
   commands appear on a later snapshot; wait for the entities/counts to update.
2. Return to **Select**. Inspect each animal and point to different sizes/colors.
   Inspect a nearby tree or grass patch to contrast stationary plants.
3. Open [Rabbit.java](../core/src/main/java/com/ecosphere/species/Rabbit.java),
   [Herbivore.java](../core/src/main/java/com/ecosphere/entity/Herbivore.java), and
   [SpeciesConfig.java](../core/src/main/java/com/ecosphere/species/SpeciesConfig.java).
4. Say: “Rabbit and Deer inherit herbivore behavior and the common Animal lifecycle.
   Their configuration differs without a renderer type switch. Plants share the
   LivingThing base but do not inherit movement.” Point to the entity UML.
5. Briefly open [EntityFactory.java](../core/src/main/java/com/ecosphere/sim/EntityFactory.java):
   “The spawn dropdown is a client of this Factory, which assigns IDs and constructs species.”

## 2:05–2:55 — Polymorphism

1. Choose **Wolf** and spawn it on valid grassland/forest. Choose **Rabbit** and
   spawn it roughly 5–10 tiles away. Return to Select, click the rabbit and press F.
   Wait for movement away from the wolf; inspect FLEEING. Do not promise a kill:
   newly spawned predators are full, and hunting is hunger-gated.
2. Press **SPACE** once after seeing the state to hold it; confirm PAUSED appears.
3. Open [PriorityBehavior.java](../core/src/main/java/com/ecosphere/behavior/PriorityBehavior.java),
   [FleeBehavior.java](../core/src/main/java/com/ecosphere/behavior/FleeBehavior.java),
   then [Simulation.java](../core/src/main/java/com/ecosphere/sim/Simulation.java)'s
   scheduled entity loops.
4. Say: “The same decide call dispatches to different strategies. PriorityBehavior
   is a Composite: Flee wins before SeekFood and Wander. The simulation similarly
   updates LivingThing references polymorphically.”
5. Press **SPACE** to resume and **F** to stop following. Point to the graph:
   “Birth/death events notify Observer listeners; the chart reads copied history.”

## 2:55–3:45 — Encapsulation

1. Select an animal. Point to its read-only energy bar and age; there is no UI field
   that directly writes private energy. Press **F5** and wait for “Saved slot 1”.
2. Scroll inside Controls to disasters, click **Drought**, and point to current weather,
   the active disaster and orange graph marker. Effects are regional; do not claim
   that a forest animal is in drought just because the command is active.
3. Open [LivingThing.java](../core/src/main/java/com/ecosphere/entity/LivingThing.java)'s
   `consumeEnergy`, `gainEnergy`, `die`; then
   [SaveService.java](../core/src/main/java/com/ecosphere/sim/SaveService.java).
4. Say: “Encapsulation protects invariants: energy is clamped and death has a cause.
   SaveService is a Memento caretaker. Saving includes timers and random streams,
   not terrain pixels. Disaster objects are Commands, with start and finish events.”
5. Press **F9**, wait for “Loaded slot 1”, and point to restored time/counts. Explain
   that the camera/selection reset, while simulation state is restored. Real file
   writes use the home-directory quick slot; use a nonvaluable slot before rehearsing.

## 3:45–4:35 — Interfaces

1. Use Select to inspect a plant, then an animal. Point out stationary versus moving
   positions. Press **N** once, then again, to compare clock-driven lighting.
2. Open [Movable.java](../core/src/main/java/com/ecosphere/entity/Movable.java),
   [Edible.java](../core/src/main/java/com/ecosphere/entity/Edible.java), and
   [NoiseGenerator.java](../core/src/main/java/com/ecosphere/gen/NoiseGenerator.java).
3. Point to Animal's implements clause and Plant's implements clause.
4. Say: “Interfaces describe capabilities without forcing unrelated inheritance.
   Animals are Movable and Edible; plants are Edible but are not Movable. Noise
   consumers can accept any NoiseGenerator. Tree deliberately supplies no food,
   so implementing a contract does not mean every species has equal food yield.”
5. Point to [WorldClock.java](../core/src/main/java/com/ecosphere/sim/WorldClock.java):
   “This Singleton is scoped per thread so the worker and presentation clocks do
   not overwrite each other. Animal and weather transitions use enum-based State.”

## 4:35–5:00 — Architecture and close

1. Open [the threading diagram](uml-threading.md) and
   [SimulationRunner.java](../core/src/main/java/com/ecosphere/sim/SimulationRunner.java).
2. Say: “Producer-Consumer separates ownership. UI Commands cross a queue; immutable
   publications cross an AtomicReference. The renderer uses its own copy, never
   updates the owner's entities, and joins workers on replacement and exit.”
3. Press **C** for the closing camera shot. Point to the feature summary in README.
   Say: “The tests cover deterministic continuation, habitat safety, persistence and
   worker lifecycle. Performance numbers use a specified workload, not a universal FPS claim.”

If behind schedule, omit extra spawns/source tabs; keep one live example and one
source file for each of the five OOP concepts. Restore 1x using the Controls button
if rehearsal changed speed. Press C before any manual navigation or follow operation.
