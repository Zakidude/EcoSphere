# EcoSphere: project overview

**GitHub:** [github.com/Zakidude/EcoSphere](https://github.com/Zakidude/EcoSphere)

## What is EcoSphere?

EcoSphere is a 2D ecosystem simulator built with Java 21 and libGDX. It creates a world with different environments, plants and animals. Organisms interact with one another and respond to changes in their surroundings. The project demonstrates how object-oriented programming can organize a system with many different objects.

## What happens in the simulation?

- **A generated world:** a seed creates the terrain. The map contains ocean, beach, grassland, forest, desert, tundra, snow and mountain biomes. Species are placed in suitable habitats.
- **Living organisms:** deer, rabbits, camels and goats eat plants. Wolves, foxes and polar bears hunt suitable prey. Vultures eat carcasses. Grass, trees and shrubs make up the plant life.
- **Survival and population changes:** animals use energy, seek food and water, sleep, age and reproduce. They can flee danger, migrate or move in herds and packs. Births and deaths change populations over time.
- **A changing environment:** weather, seasons and disasters affect the ecosystem. Dead animals leave carcasses, which feed scavengers and can help nearby plant growth as they decay.
- **An interactive interface:** users can inspect organisms, view population graphs, move around the map, change simulation speed, spawn species, trigger disasters and save or load a world.

## The four project modules

| Module | Its job | Examples |
| --- | --- | --- |
| core | Contains the simulation rules and data. It works without graphics and has no libGDX dependency. | LivingThing, Animal, Simulation |
| view | Draws terrain, organisms and visual effects; controls the camera. | MapRenderer, AnimatedEntityRenderer |
| ui | Displays panels, graphs and user controls. | InspectorPanel, ControlPanel |
| desktop | Starts the desktop application and connects the modules. | DesktopLauncher, EcoSphereApplication |

For example, when a rabbit notices a wolf, core decides how it flees, view draws its movement, and ui displays its current state and energy. Each module handles a different part of the same event.

<!-- pagebreak -->

# How the code is organized

## Classes represent the ecosystem

LivingThing stores common properties such as identity, position, age and energy. Animal adds movement and animal needs. Plant provides stationary growth. Herbivore and Predator specialize animals, while Rabbit, Deer, Wolf and the other species provide their own configuration.

For example, the inheritance chain is **Rabbit → Herbivore → Animal → LivingThing**. This lets different species reuse common code while keeping their own characteristics.

## OOP concepts used in the project

| Concept | How it is used | Main code location |
| --- | --- | --- |
| Abstraction | LivingThing defines a shared lifecycle. Its update method calls onUpdate, whose specialized work is supplied by Animal and Plant. | entity/LivingThing.java: update and onUpdate |
| Inheritance | Rabbit inherits through Herbivore and Animal from LivingThing, reusing common lifecycle and animal features. | species/Rabbit.java; entity/Herbivore.java; entity/Animal.java |
| Encapsulation | Fields such as age and energy are private. Methods control changes and keep energy within valid limits. | entity/LivingThing.java: consumeEnergy and gainEnergy |
| Polymorphism | Behaviors share the decide method, but fleeing and hunting provide different implementations. The caller uses the same interface. | behavior/BehaviorStrategy.java; FleeBehavior.java; HuntBehavior.java; PriorityBehavior.java |
| Interfaces | Movable describes movement; Edible describes an energy source. Animals implement both; plants implement Edible without movement. | entity/Movable.java; entity/Edible.java; Animal.java; Plant.java |

These locations are inside **core/src/main/java/com/ecosphere/**. Each other module also has its Java files under src/main/java/com/ecosphere/, in its own view, ui or desktop package.

## How the parts work together

The simulation advances in fixed steps on its own thread. It updates organisms and environmental systems, then provides a read-only snapshot for the interface and renderer. This keeps the world rules separate from drawing. Saved worlds preserve the seed and simulation state so the ecosystem can continue later.

Java provides the classes, interfaces and simulation logic. libGDX provides graphics and interface tools. Gradle builds the modules, and JUnit tests check the simulation. EcoSphere is an educational ecosystem model designed to demonstrate software concepts and organism interactions.

<!-- pagebreak -->

# A look at EcoSphere

![World view with the population graph, controls and minimap](screenshots/overview-world.png)

World view with the population graph, controls and minimap.

![Day/night lighting](screenshots/overview-night.png)

Day/night lighting.

![Wildfire and smoke effects](screenshots/overview-wildfire.png)

Wildfire and smoke effects.
