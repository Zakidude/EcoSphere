package com.ecosphere.entity;
/** Demonstrates abstraction of reproduction; reproduction behavior is reserved for later milestones. */
public interface Reproducible {
    boolean canReproduce();
    LivingThing reproduce();
}
