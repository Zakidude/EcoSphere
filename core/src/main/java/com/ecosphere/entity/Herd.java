package com.ecosphere.entity;
import com.ecosphere.world.SpatialGrid;
import com.ecosphere.species.SpeciesConfig.SocialKind;
import com.ecosphere.sim.SaveData;
import java.util.*;
/** Demonstrates an aggregate: membership, oldest healthy leader and shared threat are encapsulated together. */
public class Herd {
    private final long id;
    private final SocialKind kind;
    private final List<Animal> members=new ArrayList<>();
    private final List<Animal> view=Collections.unmodifiableList(members);
    private Animal leader;
    private LivingThing threat,target;
    private double headingX,headingY;
    public Herd(long id) { this(id,SocialKind.HERD); }
    protected Herd(long id,SocialKind kind) { if(id<=0)throw new IllegalArgumentException("Invalid group ID");this.id=id;this.kind=kind; }
    public long id() { return id; }
    public SocialKind kind() { return kind; }
    public List<Animal> members() { return view; }
    public Animal leader() { if(leader==null||!leader.isAlive())elect();return leader; }
    public LivingThing threat() { return threat!=null&&threat.isAlive()?threat:null; }
    public LivingThing target() { return target!=null&&target.isAlive()?target:null; }
    public double headingX() { return headingX; }public double headingY() { return headingY; }
    public void add(Animal animal) {
        Objects.requireNonNull(animal);
        if(animal.herd()!=null || animal.needs().social()!=kind || (!members.isEmpty()&&animal.species()!=members.getFirst().species()) || members.size()>=animal.needs().groupMaximum())throw new IllegalArgumentException("Invalid group membership");
        members.add(animal);animal.joinGroup(this);elect();
    }
    public void remove(Animal animal) { if(members.remove(animal)){animal.joinGroup(null);elect();} }
    private void elect() {
        Animal oldest=null,healthy=null;
        for(var animal:members)if(animal.isAlive()) {
            if(older(animal,oldest))oldest=animal;
            if(animal.energy()>=animal.maxEnergy()*animal.needs().healthyEnergyFraction()&&animal.thirst()<animal.needs().urgent()&&older(animal,healthy))healthy=animal;
        }
        leader=healthy==null?oldest:healthy;
    }
    private static boolean older(Animal candidate,Animal current) {return current==null||candidate.age()>current.age()||(candidate.age()==current.age()&&candidate.id()<current.id());}
    /** Derived decisions are prepared before any member moves, avoiding order-dependent partial observations. */
    public void refresh(SpatialGrid grid) {
        elect();threat=null;target=null;double closest=Double.POSITIVE_INFINITY,foodDistance=Double.POSITIVE_INFINITY;
        if(leader==null)return;headingX=leader.headingX();headingY=leader.headingY();
        for(var member:members)if(member.isAlive()) {
            var seen=member.preparedPerception()==null?new com.ecosphere.behavior.Perception(member,grid):member.preparedPerception();
            if(!seen.predators().isEmpty()) {
                var other=seen.predators().getFirst();double d=(member.x()-other.x())*(member.x()-other.x())+(member.y()-other.y())*(member.y()-other.y());
                if(d<closest||(d==closest&&other.id()<threat.id())){threat=other;closest=d;}
            }
            if(kind==SocialKind.PACK)for(var other:seen.prey()) {
                double f=(leader.x()-other.x())*(leader.x()-other.x())+(leader.y()-other.y())*(leader.y()-other.y());
                if(f<foodDistance||(f==foodDistance&&other.id()<target.id())){target=other;foodDistance=f;}
            }
        }
    }
    public double[] approach(Animal hunter,LivingThing food) { return new double[]{food.x(),food.y()}; }
    public void shareMeal(Animal hunter,double energy) { hunter.gainEnergy(energy); }
    public SaveData.GroupData snapshot() { elect();return new SaveData.GroupData(id,kind,leader()==null?0:leader.id(),members.stream().map(Animal::id).toList()); }
}
