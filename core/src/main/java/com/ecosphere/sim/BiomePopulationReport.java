package com.ecosphere.sim;
import com.ecosphere.species.SpeciesType;
import com.ecosphere.world.Biome;
import java.util.*;
/** Demonstrates an immutable aggregate projection of the current population by actual occupied biome. */
public record BiomePopulationReport(double time,Map<Biome,Map<SpeciesType,Long>> counts) {
    public BiomePopulationReport {
        var copy=new EnumMap<Biome,Map<SpeciesType,Long>>(Biome.class);counts.forEach((biome,row)->copy.put(biome,Map.copyOf(row)));counts=Map.copyOf(copy);
    }
    public static BiomePopulationReport sample(Simulation simulation) {
        var data=new EnumMap<Biome,Map<SpeciesType,Long>>(Biome.class);
        for(var biome:Biome.values()) {
            var row=new EnumMap<SpeciesType,Long>(SpeciesType.class);for(var type:SpeciesType.values())row.put(type,0L);data.put(biome,row);
        }
        for(var entity:simulation.entities()) {
            var row=data.get(simulation.terrain().tileAt((int)entity.x(),(int)entity.y()).biome());row.merge(entity.species(),1L,Long::sum);
        }
        return new BiomePopulationReport(simulation.time(),data);
    }
}
