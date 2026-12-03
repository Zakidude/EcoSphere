# Strategy and Composite

Sources: `core/src/main/java/com/ecosphere/behavior/`, `entity/Animal.java`,
`entity/Herbivore.java`, `entity/Predator.java`, and `sim/EntityFactory.java`.

```mermaid
classDiagram
    class BehaviorStrategy {
        <<interface>>
        +decide(Animal self, Perception perception, double dt) Steering
        +snapshot() BehaviorData
    }
    BehaviorStrategy <|.. WanderBehavior
    BehaviorStrategy <|.. FleeBehavior
    BehaviorStrategy <|.. HuntBehavior
    BehaviorStrategy <|.. SeekFoodBehavior
    BehaviorStrategy <|.. PriorityBehavior
    PriorityBehavior o-- "0..*" BehaviorStrategy : ordered children
    Animal --> BehaviorStrategy : setBehavior
    class SteeringProcessor { <<interface>> }
    SteeringProcessor <|.. ObstacleAvoidance
    ObstacleAvoidance o-- SteeringProcessor : wrapped transformation
    Animal --> ObstacleAvoidance : final steering result
    ObstacleAvoidance --> TerrainGenerator : safe path probes
    BehaviorStrategy ..> Steering : immutable result
    BehaviorStrategy ..> Perception : read local neighbors
    Perception --> SpatialGrid : spatial query
    WanderBehavior --> Random : injected stream
    EntityFactory ..> Animal : configureBehavior
    Herbivore ..> PriorityBehavior : Flee SeekFood Wander
    Predator ..> PriorityBehavior : Hunt Wander
```

The first non-null strategy result wins. A zero Steering is an applicable stop;
null means try the next child. Plant growth uses lifecycle hooks, not strategies.
