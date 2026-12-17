package com.ecosphere.entity;
import com.ecosphere.sim.*;
import com.ecosphere.species.SpeciesType;
/** Demonstrates Edible polymorphism and encapsulation of a finite, decaying energy store. */
public final class Carcass implements Edible {
    private final long id;private final SpeciesType species;private final double x,y,size;
    private double energy,remaining;
    public Carcass(long id,SpeciesType species,double x,double y,double size) { this(new SaveData.CarcassData(id,species,x,y,size,size*SeasonEffects.energyPerSize(),SeasonEffects.carcassSeconds())); }
    public Carcass(SaveData.CarcassData data) {
        if(data.id()<1||data.species()==null||!data.species().isAnimal()||!Double.isFinite(data.x())||!Double.isFinite(data.y())||data.x()<0||data.y()<0||data.x()>=4096||data.y()>=4096||!Double.isFinite(data.size())||data.size()<=0||!Double.isFinite(data.energy())||data.energy()<0||data.energy()>data.size()*SeasonEffects.energyPerSize()||!Double.isFinite(data.remaining())||data.remaining()<0||data.remaining()>SeasonEffects.carcassSeconds())throw new IllegalArgumentException("Invalid carcass");
        id=data.id();species=data.species();x=data.x();y=data.y();size=data.size();energy=data.energy();remaining=data.remaining();
    }
    public long id(){return id;}public double x(){return x;}public double y(){return y;}public double size(){return size;}
    public double remaining(){return remaining;}
    public void update(double dt,double heat,SeasonEffects effects) { if(!Double.isFinite(dt)||dt<0||!Double.isFinite(heat)||heat<0||heat>1)throw new IllegalArgumentException("Invalid decay");remaining=Math.max(0,remaining-dt*effects.decay()*(1+heat*SeasonEffects.heatDecay()));if(remaining==0)energy=0; }
    @Override public double energyValue(){return energy;}
    @Override public void beEaten(){energy=0;}
    public SaveData.CarcassData snapshot(){return new SaveData.CarcassData(id,species,x,y,size,energy,remaining);}
}
