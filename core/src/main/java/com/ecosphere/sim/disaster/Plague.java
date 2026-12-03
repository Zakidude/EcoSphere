package com.ecosphere.sim.disaster;
import com.ecosphere.sim.*;
import com.ecosphere.species.SpeciesType;
import com.ecosphere.entity.DeathCause;
import java.util.*;
/** Demonstrates an instant Command selecting an exact seeded percentage without replacement. */
public final class Plague extends TimedDisaster {
    @Override public Disaster copyFor(Simulation receiver) { return new Plague(receiver,species,fraction); }
    @Override public Kind kind() { return Kind.PLAGUE; }
    private final SpeciesType species;
    private final double fraction;
    public Plague(Simulation sim,SpeciesType species) { this(sim,species,WeatherEffects.plagueFraction()); }
    public Plague(Simulation sim,SpeciesType species,double fraction) {
        super(sim,0);this.species=Objects.requireNonNull(species);
        if(!Double.isFinite(fraction)||fraction<0||fraction>1)throw new IllegalArgumentException("Invalid plague fraction");
        this.fraction=fraction;
    }
    @Override public String name() { return "Plague ("+species+")"; }
    @Override protected void onStart() {
        var victims=simulation().randomizedDisasterTargets(species);
        int count=(int)Math.round(victims.size()*fraction);
        for(int i=0;i<count;i++)victims.get(i).die(DeathCause.PLAGUE);
    }
}
