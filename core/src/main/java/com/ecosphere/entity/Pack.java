package com.ecosphere.entity;
import com.ecosphere.species.SpeciesConfig.SocialKind;
/** Demonstrates aggregate inheritance: a pack adds flank coordination and bounded energy sharing to a Herd. */
public final class Pack extends Herd {
    public Pack(long id) { super(id,SocialKind.PACK); }
    @Override public double[] approach(Animal hunter,LivingThing food) {
        if(Math.hypot(hunter.x()-food.x(),hunter.y()-food.y())<=hunter.needs().closeHuntRadius())return super.approach(hunter,food);
        int rank=0;for(var member:members())if(member.id()<hunter.id())rank++;
        double angle=rank*Math.PI*2/members().size(),radius=hunter.needs().flankRadius();
        return new double[]{food.x()+Math.cos(angle)*radius,food.y()+Math.sin(angle)*radius};
    }
    @Override public void shareMeal(Animal hunter,double energy) {
        var eligible=members().stream().filter(Animal::isAlive).filter(a->a.energy()<a.maxEnergy()&&Math.hypot(a.x()-hunter.x(),a.y()-hunter.y())<=hunter.needs().mealShareRadius()).toList();
        if(eligible.isEmpty()){super.shareMeal(hunter,energy);return;}
        double share=energy/eligible.size();for(var member:eligible)member.gainEnergy(share);
    }
}
