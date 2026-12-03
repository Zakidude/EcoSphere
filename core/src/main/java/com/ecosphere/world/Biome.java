package com.ecosphere.world;

/** Demonstrates encapsulation by associating immutable display metadata with each biome. */
public enum Biome {
    OCEAN("Ocean", 30, 82, 140),
    BEACH("Beach", 225, 210, 151),
    GRASSLAND("Grassland", 113, 168, 73),
    FOREST("Forest", 35, 105, 59),
    DESERT("Desert", 220, 177, 92),
    TUNDRA("Tundra", 143, 157, 139),
    SNOW("Snow", 237, 244, 247),
    MOUNTAIN("Mountain", 110, 108, 112);

    private final String displayName;
    private final int red;
    private final int green;
    private final int blue;

    Biome(String displayName, int red, int green, int blue) {
        this.displayName = displayName;
        this.red = red;
        this.green = green;
        this.blue = blue;
    }

    public String displayName() { return displayName; }
    public int red() { return red; }
    public int green() { return green; }
    public int blue() { return blue; }
}
