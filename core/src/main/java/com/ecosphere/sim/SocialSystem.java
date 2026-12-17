package com.ecosphere.sim;
import com.ecosphere.entity.*;
import com.ecosphere.world.SpatialGrid;
import com.ecosphere.species.SpeciesConfig.SocialKind;
import java.util.*;
/** Demonstrates composition of aggregate objects with deterministic recruitment, succession and restoration. */
public final class SocialSystem {
    private static final int RECRUIT_TICKS=20;
    private final List<Herd> groups=new ArrayList<>();
    private long nextId=1;
    public List<Herd> groups() { return Collections.unmodifiableList(groups); }
    public void recruit(List<LivingThing> entities,SpatialGrid grid) { recruit(entities,grid,-1); }
    private void recruit(List<LivingThing> entities,SpatialGrid grid,long phase) {
        for(var entity:entities)if(phase<0||Math.floorMod(entity.id(),RECRUIT_TICKS)==phase)entity.animal().filter(a->a.isAlive()&&a.herd()==null&&a.needs().social()!=SocialKind.NONE).ifPresent(first->{
            var nearby=grid.queryRadiusUnordered(first.x(),first.y(),first.needs().groupRadius()).stream().flatMap(e->e.animal().stream())
                .filter(a->a.herd()==null&&a.species()==first.species()).sorted(Comparator.comparingDouble((Animal a)->Math.hypot(a.x()-first.x(),a.y()-first.y())).thenComparingLong(Animal::id))
                .limit(first.needs().groupMaximum()).toList();
            if(nearby.size()<first.needs().groupMinimum())return;
            Herd group=first.needs().social()==SocialKind.PACK?new Pack(nextId++):new Herd(nextId++);nearby.forEach(group::add);groups.add(group);
        });
    }
    public void update(List<LivingThing> entities,SpatialGrid grid,long tick) {
        for(int index=groups.size()-1;index>=0;index--) {
            var group=groups.get(index);
            for(int member=group.members().size()-1;member>=0;member--)if(!group.members().get(member).isAlive())group.remove(group.members().get(member));
            if(group.members().isEmpty()||group.members().size()<group.members().getFirst().needs().groupMinimum()) {
                while(!group.members().isEmpty())group.remove(group.members().getLast());groups.remove(index);
            }
        }
        recruit(entities,grid,Math.floorMod(tick,RECRUIT_TICKS));
        for(var group:groups)group.refresh(grid);
    }
    public void remove(LivingThing entity) { entity.animal().ifPresent(a->{if(a.herd()!=null)a.herd().remove(a);}); }
    public SaveData.SocialData snapshot() { return new SaveData.SocialData(nextId,groups.stream().filter(g->!g.members().isEmpty()).map(Herd::snapshot).toList()); }
    public static SocialSystem restore(SaveData.SocialData data,Map<Long,LivingThing> entities) {
        var system=new SocialSystem();if(data==null)return system;if(data.nextId()<1)throw new IllegalArgumentException("Invalid next group ID");system.nextId=data.nextId();var ids=new HashSet<Long>();var members=new HashSet<Long>();
        for(var saved:data.groups()) {
            if(saved.id()<=0||saved.id()>=data.nextId()||!ids.add(saved.id())||saved.kind()==null||saved.kind()==SocialKind.NONE||saved.members().isEmpty())continue;
            Herd group=saved.kind()==SocialKind.PACK?new Pack(saved.id()):new Herd(saved.id());
            for(long id:saved.members()) {var entity=entities.get(id);if(entity==null||!entity.isAlive()||members.contains(id))continue;
                var animal=entity.animal().orElse(null);if(animal==null||animal.needs().social()!=saved.kind()||(!group.members().isEmpty()&&animal.species()!=group.members().getFirst().species())||group.members().size()>=animal.needs().groupMaximum())continue;
                group.add(animal);members.add(id);
            }
            if(group.leader()!=null)system.groups.add(group);
        }
        return system;
    }
}
