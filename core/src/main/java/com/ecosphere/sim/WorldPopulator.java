package com.ecosphere.sim;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.species.*;
import com.ecosphere.world.Biome;
import java.util.*;
/** Demonstrates composition and seeded dependency injection: a stratified whole-world biome population. */
public final class WorldPopulator {
    /** Immutable weighted candidate from a particular region and biome. */
    private record Patch(int x,int y,Biome biome,double fraction) { }
    private final TerrainGenerator terrain;
    private final Random random;
    public WorldPopulator(TerrainGenerator terrain,Random random) { this.terrain=Objects.requireNonNull(terrain);this.random=Objects.requireNonNull(random); }
    public void populate(Simulation simulation) {
        int size=PopulationConfig.regionSize(),world=PopulationConfig.worldSize(),samples=PopulationConfig.samplesPerRegion();
        int sampleSide=(int)Math.sqrt(samples);
        var patches=new ArrayList<Patch>();
        for(int y=0;y<world;y+=size)for(int x=0;x<world;x+=size) {
            var counts=new EnumMap<Biome,Integer>(Biome.class);
            for(int i=0;i<samples;i++) {
                double px=x+(i%sampleSide+.5)*size/sampleSide,py=y+(i/sampleSide+.5)*size/sampleSide;
                counts.merge(terrain.biomeAt((int)px,(int)py),1,Integer::sum);
            }
            for(var biome:Biome.values())if(counts.containsKey(biome))patches.add(new Patch(x,y,biome,counts.get(biome)/(double)samples));
        }
        // Species-ordered stratified weighted sampling covers the whole map instead of filling western regions first.
        double animalWeight=0,plantWeight=0;
        for(var patch:patches)for(var type:SpeciesType.values()) {
            double weight=patch.fraction()*PopulationConfig.density(patch.biome(),type);
            if(type.isAnimal())animalWeight+=weight;else plantWeight+=weight;
        }
        for(var type:SpeciesType.values()) {
            double total=0;for(var patch:patches)total+=weight(patch,type);
            if(total==0)continue;
            double scale=type.isAnimal()?PopulationConfig.initialAnimalBudget()/animalWeight:PopulationConfig.initialPlantBudget()/plantWeight;
            int count=Math.min(SpeciesConfig.forType(type).hardCap(),(int)Math.round(total*scale));
            if(count==0)continue;
            double stride=total/count,cursor=random.nextDouble()*stride,cumulative=0;int selected=0;
            for(var patch:patches) {
                cumulative+=weight(patch,type);
                while(selected<count && cursor<cumulative) {
                    for(int attempt=0;attempt<PopulationConfig.placementAttempts();attempt++) {
                        double x=patch.x()+random.nextDouble()*size,y=patch.y()+random.nextDouble()*size;
                        if(terrain.biomeAt((int)x,(int)y)!=patch.biome())continue;
                        var placed=simulation.spawn(type,x,y);
                        if(placed.isPresent()) {
                            var entity=placed.get();entity.initializePopulation(
                                PopulationConfig.initialMinimumAgeFraction()+random.nextDouble()*PopulationConfig.initialAgeRange(),
                                PopulationConfig.initialMinimumEnergyFraction()+random.nextDouble()*PopulationConfig.initialEnergyRange(),random.nextDouble());
                            break;
                        }
                    }
                    selected++;cursor+=stride;
                }
            }
        }
    }
    private static double weight(Patch patch,SpeciesType type) { return patch.fraction()*PopulationConfig.density(patch.biome(),type); }
}
