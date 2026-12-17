# Twenty likely viewer questions

1. **Why chunks?** A 4096-square world is much larger than the screen. 32-square
   chunks allow bounded generation, caching, culling and texture lifetimes.
2. **Why a spatial grid?** Nearby-food/threat queries visit local buckets instead
   of comparing every animal with every entity. Typical cells are 16 tiles wide.
3. **Why separate core from view?** Pure Java simulation is headless-testable and
   independent of graphics resources, input timing and platform rendering APIs.
4. **How is determinism achieved?** Seeded streams, stable entity order, fixed
   timesteps and the same tick-indexed command sequence produce reproducible state.
   Seed alone is insufficient when user commands or camera-dependent LOD differ.
5. **Does FPS change the world?** With LOD off, the render loop does not supply
   simulation delta. The owner runs fixed worker intervals; rendering consumes copies.
6. **What does an abstract class add?** LivingThing centralizes lifecycle invariants
   while requiring subclass hooks for varying update work.
7. **Why both inheritance and interfaces?** Inheritance shares lifecycle machinery;
   interfaces express separate capabilities such as movement, eating and noise sampling.
8. **Where is polymorphism visible?** The update loop calls common entity hooks;
   priority strategies call decide without switching on a concrete species.
9. **Why not use inheritance for every behavior?** A swappable Strategy can change
   decision logic at runtime without adding a new animal subclass for each situation.
10. **What is the Composite here?** PriorityBehavior implements BehaviorStrategy
    and owns ordered BehaviorStrategy children. First applicable steering wins.
11. **How are species created?** EntityFactory centralizes concrete construction,
    IDs and initial strategies; Simulation checks habitat and population caps.
12. **What observes events?** PopulationTracker maintains history/counters; the
    presentation event bus invalidates graphs and feeds death-animation snapshots.
13. **Is WorldClock truly global?** It is a thread-scoped Singleton. Each owner or
    presentation thread obtains its own clock to avoid cross-thread writes.
14. **What does Decorator mean for terrain?** FractalNoise wraps NoiseGenerator,
    combines octaves, and still exposes the same sample contract.
15. **Are State and Strategy the same?** State describes lifecycle/weather modes;
    Strategy supplies interchangeable decisions. This project uses enum-based State,
    not separate state classes for each enum member.
16. **What does saving preserve?** Causal timers, RNG streams, entities, weather,
    disasters, counters/history, allocator and LOD configuration. Terrain regenerates
    from seed. UI camera, selection and cosmetic animation are not causal save data.
17. **Can a tick snapshot be saved directly?** No. Presentation transfers use
    placeholder RNG/strategy data for efficiency. SaveService captures a full Memento
    from the owner via the command queue; format 6 migrates supported formats 1–5.
18. **What prevents races and leaked workers?** One worker owns mutable simulation;
    queued commands and immutable publications cross the boundary. Load/new-world/
    exit stop and join workers. View resources remain render-thread-owned.
19. **What are the performance tradeoffs?** LRU caches and culling bound graphics
    work; local queries reduce simulation work. Optional LOD updates distant entities
    every fourth tick but changes camera-dependent outcomes. Documented timings exclude
    publication/render overhead and depend on hardware and workload.
20. **Is this a scientifically calibrated ecosystem?** No. It demonstrates OOP,
    procedural worlds and population interactions with explicitly tuned game rules.
    Seed-42 survival tests validate that chosen scenario, not ecological realism or
    survival under arbitrary disasters. Parent IDs and child counts track basic lineage;
    evolutionary genetics are not modeled.
