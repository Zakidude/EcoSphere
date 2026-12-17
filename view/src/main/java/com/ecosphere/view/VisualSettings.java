package com.ecosphere.view;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.ecosphere.world.Biome;
import com.ecosphere.species.SpeciesType;
import com.ecosphere.species.SpeciesConfig;
/** Demonstrates encapsulation of view-only quality controls and terrain, water, prop and lighting tunables. */
public final class VisualSettings extends InputAdapter {
    /** Demonstrates a closed set of presentation quality strategies. */
    public enum Quality { HIGH, LOW }
    private Quality quality=Quality.HIGH;
    private boolean lighting=true;
    /** Original presentation uses each species' unmodified simulation size. */
    public float entityScale(SpeciesType species) { return 1; }
    public static int speciesColor(SpeciesType species) { return SpeciesConfig.forType(species).color(); }
    public float outlinePixels(SpeciesType species) { return 0; }
    public float dotZoom() { return 1.4f; }
    public float minimumDotPixels() { return 2; }
    public Quality quality() { return quality; }
    public boolean lighting() { return lighting; }
    public int pixelsPerTile(Quality quality) { return quality==Quality.HIGH ? 4 : 2; }
    public int gutter() { return 1; }
    public int newChunksPerFrame() { return 2; }
    public int uploadsPerFrame() { return 2; }
    public int rasterQueueCapacity() { return 512; }
    public double borderBlendStrength() { return 1; }
    public double tileVariation() { return .045; }
    public double detailAmplitude(Quality quality) { return quality==Quality.HIGH ? .055 : .018; }
    public double coastLevel() { return .35; }
    public int shallowWater() { return 0x43a9bd; }
    public int deepWater() { return 0x173b71; }
    public int foamColor() { return 0xe0f2db; }
    public double foamStrength() { return .60; }
    public float shimmerStrength() { return quality==Quality.HIGH ? .025f : 0; }
    public float shimmerSpeed() { return .8f; }
    public float shimmerScale() { return .55f; }
    public int propCellSize() { return 8; }
    public float propMaxZoom() { return 1.3f; }
    public double propProbability(Biome biome) {
        return switch(biome) { case FOREST->.36;case DESERT->.18;case MOUNTAIN->.28;case GRASSLAND->.14;case TUNDRA->.16;default->0; };
    }
    public float propSize(DecorationGenerator.Kind kind) {
        return switch(kind) { case TREE->3.4f;case CACTUS->2.2f;case ROCK->1.8f;case FLOWERS->.8f;case SNOW->2.3f; };
    }
    public float propScaleMin() { return .8f; }
    public float propScaleRange() { return .4f; }
    public double propJitterInset() { return .15; }
    public double propJitterRange() { return .7; }
    public double noonFraction() { return .22; }
    public double sunsetFraction() { return .48; }
    public double nightStartFraction() { return .62; }
    public double nightEndFraction() { return .88; }
    public float shadowNorthBias() { return .35f; }
    public float shadowAltitudeScale() { return .25f; }
    public float shadowNightStrength() { return .08f; }
    public float shadowDayStrength() { return .22f; }
    public float shadowLength() { return 2.2f; }
    public float shadowWidth() { return .5f; }
    public float shadowOpacity() { return .85f; }
    public float animalLightRetention() { return .65f; }
    public int dawnColor() { return 0xf0b88c; }
    public int dayColor() { return 0xffffff; }
    public int duskColor() { return 0xeba180; }
    public int nightColor() { return 0x526ba3; }
    public int weatherColumns() { return 12; }
    public int weatherRows() { return 8; }
    public float weatherFadeRate() { return 2.5f; }
    public int weatherParticleLimit() { return quality==Quality.HIGH ? 640 : 240; }
    public int fireParticleBudget() { return quality==Quality.HIGH ? 160 : 60; }
    public int maxVisualFires() { return 16; }
    public float stormTintAlpha() { return .24f; }
    public float droughtTintAlpha() { return .13f; }
    public float lightningPeriod() { return 6.5f; }
    public float lightningDuration() { return .13f; }
    public float rainSpeed() { return 1.1f; }
    public float snowSpeed() { return .12f; }
    @Override public boolean keyDown(int keycode) {
        if(keycode==Input.Keys.N) { lighting=!lighting;return true; }
        if(keycode==Input.Keys.F3) { quality=quality==Quality.HIGH ? Quality.LOW : Quality.HIGH;return true; }
        return false;
    }
}
