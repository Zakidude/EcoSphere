# Simulation and event flow

Sources: `core/src/main/java/com/ecosphere/sim/`, `event/`, `sim/disaster/`,
`ui/src/main/java/com/ecosphere/ui/PopulationGraphModel.java`.

```mermaid
classDiagram
    Simulation *-- EntityFactory
    Simulation *-- SpatialGrid
    Simulation *-- WeatherSystem
    Simulation *-- EventBus
    Simulation *-- PopulationTracker
    Simulation o-- "0..*" LivingThing : ordered ownership
    Simulation o-- "0..*" Disaster : active commands
    Simulation --> TerrainGenerator : immutable seeded terrain
    Simulation --> WorldClock : thread-scoped singleton
    EntityFactory ..> LivingThing : construct species
    EventBus ..> SimEvent : publish
    EventBus --> PopulationTracker : listener
    PopulationTracker *-- "0..*" Sample : historical counts
    Disaster <|.. TimedDisaster
    TimedDisaster <|-- Drought
    TimedDisaster <|-- Blizzard
    TimedDisaster <|-- Wildfire
    TimedDisaster <|-- Plague
    TimedDisaster <|-- Meteor
    TimedDisaster --> EventBus : started and ended
    PopulationGraphModel --> PopulationTracker : read render copy
    PopulationGraphModel --> EventBus : presentation notifications
    SaveService --> SaveData : persist and validate
    Simulation ..> SaveData : full causal memento
```

Event order on the owner is synchronous. Death notifications precede removal.
In the desktop application, view listeners subscribe to the presentation bus;
immutable notifications cross the thread boundary before that bus dispatches them.
