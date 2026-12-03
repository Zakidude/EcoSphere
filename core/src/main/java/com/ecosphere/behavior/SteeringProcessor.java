package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
import com.ecosphere.gen.TerrainGenerator;
/** Demonstrates a composable steering-transformation abstraction independent of behavior selection. */
@FunctionalInterface
public interface SteeringProcessor {
    Steering apply(Animal self,TerrainGenerator terrain,Steering desired,double dt);
    static SteeringProcessor identity() { return (self,terrain,desired,dt)->desired; }
}
