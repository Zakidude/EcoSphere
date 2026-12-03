# EcoSphere

2D ecosystem simulator in Java 21 with libGDX. Goal: demonstrate OOP
concepts (abstraction, inheritance, polymorphism, encapsulation) and
design patterns in a large, multi-biome, procedurally generated world.

## Architecture (Gradle multi-module)
- `core`: pure simulation. NO libGDX imports. Ever.
- `view`: libGDX rendering and camera.
- `ui`: panels, graphs, controls.
- `desktop`: launcher.

Packages under core: world, gen, entity, species, behavior, event, sim.

## Rules
- Fields private; access through methods (encapsulation).
- Prefer interfaces and abstract classes; no `instanceof` chains where
  polymorphism works.
- Patterns: Factory (EntityFactory), Strategy (BehaviorStrategy),
  Observer (EventBus), Singleton (WorldClock).
- Every core class needs JUnit 5 tests.
- Simulation must be deterministic for a given seed (inject Random).
- Javadoc on each class stating which OOP concept it demonstrates.
- Keep DESIGN.md updated: class -> concept it demonstrates.

## Workflow
- Do only the requested milestone. Do not build ahead.
- Run `./gradlew build` and fix all errors and test failures before finishing.
- End with a summary: files added, how to run, what is left.