# Entity hierarchy

Source: `core/src/main/java/com/ecosphere/entity/` and `core/src/main/java/com/ecosphere/species/`.

```mermaid
classDiagram
    class LivingThing {
        <<abstract>>
        -long id
        -double age
        -double energy
        +update(double dt)
        +consumeEnergy(double amount)
        +snapshot() EntityData
    }
    class Animal { <<abstract>> }
    class Herbivore { <<abstract>> }
    class Predator { <<abstract>> }
    class Plant { <<abstract>> }
    class Movable { <<interface>> }
    class Edible { <<interface>> }
    class Reproducible { <<interface>> }
    LivingThing ..|> Reproducible
    LivingThing <|-- Animal
    LivingThing <|-- Plant
    Animal ..|> Movable
    Animal ..|> Edible
    Plant ..|> Edible
    Animal <|-- Herbivore
    Animal <|-- Predator
    Herbivore <|-- Deer
    Herbivore <|-- Rabbit
    Predator <|-- Wolf
    Predator <|-- Fox
    Plant <|-- Grass
    Plant <|-- Tree
    LivingThing --> SpeciesConfig : immutable configuration
    Animal --> BehaviorStrategy : swappable
    Animal --> AnimalState : guarded state
```

`update` is a final Template Method: shared aging surrounds subclass lifecycle hooks.
Plant remains stationary; inheritance does not force it to implement Movable.
