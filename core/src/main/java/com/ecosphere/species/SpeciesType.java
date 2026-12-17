package com.ecosphere.species;
/** Demonstrates encapsulation of species identity and presentation/ecology groups without subclass checks. */
public enum SpeciesType {
    DEER(true), RABBIT(true), WOLF(true), FOX(true), GRASS(false), TREE(false),
    CAMEL(true), GOAT(true), POLAR_BEAR(true), SHRUB(false), VULTURE(true);
    private final boolean animal;
    SpeciesType(boolean animal) { this.animal=animal; }
    public boolean isAnimal() { return animal; }
}
