# Thread ownership and snapshot handoff

Sources: `core/src/main/java/com/ecosphere/sim/SimulationRunner.java`,
`sim/Simulation.java`, and `desktop/src/main/java/com/ecosphere/desktop/EcoSphereApplication.java`.

```mermaid
classDiagram
    class SimulationRunner {
        -Thread thread
        -ConcurrentLinkedQueue commands
        -AtomicReference latest
        +submit(Consumer command)
        +latest() Snapshot
        +acknowledge(long offset)
        +close()
    }
    class Snapshot {
        <<immutable>>
        +long sequence
        +long publishedNanos
        +SaveData state
        +List events
    }
    SimulationRunner *-- Simulation : exclusive owner
    SimulationRunner --> Snapshot : publishes at 20 Hz
    EcoSphereApplication --> Snapshot : consumes latest
    EcoSphereApplication --> SimulationRunner : submit and join
    EcoSphereApplication *-- PresentationWorld : render-owned copy
    PresentationWorld ..> Simulation : same class in presentation mode
    GameUi --> PresentationWorld : query copied state
    AnimatedEntityRenderer --> PresentationWorld : interpolate
    WorldActions --> SimulationRunner : queued via desktop
```

```mermaid
sequenceDiagram
    participant UI as Render thread and UI
    participant Q as FIFO queue
    participant Worker as Simulation worker
    participant Latest as AtomicReference Snapshot
    UI->>Q: spawn / remove / pause / save / load / new world
    Worker->>Q: drain at worker-cycle start
    Worker->>Worker: fixed 0.05-second advance
    Worker->>Latest: immutable state and events
    UI->>Latest: read latest publication
    UI->>UI: rebuild private presentation copy and interpolate
    UI->>Worker: acknowledge consumed event prefix
    Note over UI,Worker: Replacement and exit stop and join the old worker
```

Presentation SaveData-shaped transfers contain placeholder RNG/strategy internals;
they must not be used as actual saves. SaveService captures the complete causal
Memento on the owner. PresentationWorld is an architectural role, not a Java class.
