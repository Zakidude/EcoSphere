package com.ecosphere.view;
import com.ecosphere.sim.SaveData;
import com.ecosphere.species.*;
import java.util.*;
/** Demonstrates a view projection consuming only immutable snapshot records, never owned core entities. */
public final class MinimapPopulationModel {
    /** Encapsulates species groups and their minimap legend colors. */
    public enum Group { HERBIVORES(0x73EDBE),PREDATORS(0xFF715E),PLANTS(0xF0D57D);
        private final int color;Group(int color){this.color=color;}public int color(){return color;}
    }
    /** Immutable normalized marker; world coordinates are projected into [0,1]. */
    public record Dot(double x,double y,Group group) { }
    private static final Map<SpeciesType,Group> GROUPS;
    static {
        var groups=new EnumMap<SpeciesType,Group>(SpeciesType.class);
        for(var type:SpeciesType.values())groups.put(type,!type.isAnimal()?Group.PLANTS:(SpeciesConfig.forType(type).preyTypes().isEmpty()||SpeciesConfig.forType(type).preyTypes().stream().anyMatch(SpeciesType::isAnimal))?Group.PREDATORS:Group.HERBIVORES);
        GROUPS=Map.copyOf(groups);
    }
    private List<Dot> dots=List.of();
    public void update(List<SaveData.EntityData> snapshot) {
        // Plants first, then herbivores and predators so animals stay readable in dense cells.
        dots=snapshot.stream().filter(SaveData.EntityData::alive).map(e->new Dot(e.x()/4096,e.y()/4096,GROUPS.get(e.species())))
            .sorted(Comparator.comparingInt(d->d.group()==Group.PLANTS?0:d.group()==Group.HERBIVORES?1:2)).toList();
    }
    public List<Dot> dots() { return dots; }
}
