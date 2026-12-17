# EcoSphere: simple OOP presentation guide

One shared explanation for all four members

## What is our project?

EcoSphere is a 2D ecosystem simulator made with Java 21 and libGDX. It generates a world with different biomes, plants and animals. Animals move, eat, drink, reproduce and react to their surroundings. We use this project to demonstrate OOP concepts through real classes and working features.

**Opening sentence:** “Our project is EcoSphere. It simulates an ecosystem, and we will explain how abstraction, inheritance, encapsulation, polymorphism and interfaces are used in its code.”

## What does each module do?

| Module | Simple explanation | Example files |
| --- | --- | --- |
| core | The brain: terrain, organisms, behavior and simulation rules. Pure Java, without libGDX. | LivingThing.java, Animal.java, Simulation.java |
| view | Draws the world and handles the camera and creature animations. | MapRenderer.java, CameraController.java |
| ui | Displays panels, buttons, graphs and entity information. | InspectorPanel.java, ControlPanel.java |
| desktop | Starts the application and connects the modules. | DesktopLauncher.java, EcoSphereApplication.java |

## Where are these files?

Expand a module, then open **src/main/java/com/ecosphere/**. The folder name after that tells you the responsibility.

Inside core: **entity** contains parent classes and capability interfaces; **species** contains Rabbit, Wolf and other species; **behavior** contains movement decisions; **gen** generates terrain; **world** contains tiles, chunks and the spatial grid; **sim** runs the simulation; **event** contains notifications.

For example, the full path to LivingThing is:

`core/src/main/java/com/ecosphere/entity/LivingThing.java`

All short file paths on the next two pages start inside **core/src/main/java/com/ecosphere/**. Use Ctrl+F in the editor to find the named method or declaration.

## Launch for the presentation

From the EcoSphere project folder, run:

```powershell
.\gradlew.bat :desktop:run --args="--demo"
```

Wait for loading. Select an animal to show its information, then open the code. The main explanation is the relationship between the classes and methods below.

<!-- pagebreak -->

# OOP concepts: what to open and say

## 1. Abstraction: a common structure with specialized details

**Meaning:** define the important operations while leaving the varying details to subclasses.

**Open:** entity/LivingThing.java. Find **abstract class LivingThing**, **update(double dt)** and **abstract void onUpdate(double dt)**. Then open entity/Animal.java and entity/Plant.java and find their **onUpdate** methods.

**Say:** “LivingThing is an abstract parent class. It defines the common lifecycle. Its update method handles shared aging and calls onUpdate. Animals and plants provide their own onUpdate implementation. We cannot create a LivingThing directly.”

**Important:** update is final in this project; subclasses customize onUpdate.

## 2. Inheritance: reuse a parent class

**Meaning:** a child class receives and specializes the features of its parent.

**Open:** species/Rabbit.java, entity/Herbivore.java and entity/Animal.java. Point to the **extends** declarations.

```java
public final class Rabbit extends Herbivore
public abstract class Herbivore extends Animal
public abstract class Animal extends LivingThing
```

**Say:** “Rabbit inherits from Herbivore, which inherits from Animal and then LivingThing. A rabbit therefore reuses shared animal and lifecycle code. We do not write age, energy and movement handling again for every species.”

The lines above show class declarations with their bodies omitted. Animal also implements interfaces, shown on page 3.

## 3. Encapsulation: protect the object's data

**Meaning:** keep fields private and change them through controlled methods.

**Open:** entity/LivingThing.java. Find **private double age**, **private double energy**, **consumeEnergy** and **gainEnergy**.

**Say:** “Energy and age are private. Other classes cannot directly assign any value to them. They use methods that enforce rules. For example, gainEnergy clamps energy to the maximum, and consumeEnergy prevents it from becoming negative.”

**Show in the app:** select an animal and point to its age and energy bar. Then show the private fields and guarded methods in the source. The source code is the evidence for encapsulation.

<!-- pagebreak -->

# OOP concepts: polymorphism and interfaces

## 4. Polymorphism: one call, different implementations

**Meaning:** call a common method through a parent type or interface; the actual object supplies the implementation.

**Open:** behavior/BehaviorStrategy.java and find **decide**. Then open behavior/FleeBehavior.java and behavior/HuntBehavior.java and point to their **@Override** decide methods.

**Show the call:** in behavior/PriorityBehavior.java, find:

```java
Steering result = behaviors.get(index).decide(self, perception, dt);
```

**Say:** “Each item is a BehaviorStrategy. The same decide call can execute FleeBehavior, HuntBehavior or another implementation. Flee moves away from danger; Hunt moves toward prey. This is runtime polymorphism through method overriding.”

**If asked about overloading:** LivingThing has die() and die(DeathCause cause). The same name with different parameters is method overloading. The decide implementations above demonstrate overriding.

## 5. Interfaces: describe a capability

**Meaning:** an interface defines operations that implementing classes must provide.

**Open:** entity/Movable.java and entity/Edible.java. Movable declares movement methods such as speed and moveTo; Edible declares energyValue and beEaten.

**Then show:** entity/Animal.java and entity/Plant.java.

```java
public abstract class Animal extends LivingThing implements Movable, Edible
public abstract class Plant extends LivingThing implements Edible
```

**Say:** “Animals can move and be eaten, so Animal implements Movable and Edible. Plants implement Edible but do not implement Movable. Interfaces let us describe capabilities separately from the inheritance hierarchy.”

## Simple presentation order

1. Introduce EcoSphere and the four modules using page 1.
2. Open LivingThing: explain abstraction and encapsulation.
3. Open Rabbit, Herbivore and Animal: explain inheritance.
4. Open BehaviorStrategy, FleeBehavior, HuntBehavior and PriorityBehavior: explain polymorphism.
5. Open Movable and Edible, then compare Animal with Plant: explain interfaces.

**Closing sentence:** “Our classes share common code through inheritance, protect data through encapsulation, expose contracts through abstraction and interfaces, and supply different implementations through polymorphism.”
