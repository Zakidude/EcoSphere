package com.ecosphere.sim;
import com.ecosphere.entity.*;
import com.ecosphere.gen.TerrainGenerator;
import java.util.*;
/** Demonstrates aggregate ownership of capped carcasses and temporary nutrient patches. */
public final class CarcassSystem {
    private long nextId=1;
    private final List<Carcass> bodies=new ArrayList<>();
    private final List<SaveData.NutrientData> nutrients=new ArrayList<>();
    public Carcass leave(Animal animal) { if(bodies.size()>=SeasonEffects.carcassCap())bodies.removeFirst();var c=new Carcass(nextId++,animal.species(),animal.x(),animal.y(),animal.size());bodies.add(c);return c; }
    public List<Carcass> bodies(){return Collections.unmodifiableList(bodies);}
    public Optional<Carcass> nearest(double x,double y,double radius) {
        Carcass nearest=null;double best=Double.POSITIVE_INFINITY;
        for(int index=0;index<bodies.size();index++) {
            var body=bodies.get(index);if(body.energyValue()<=0)continue;
            double distance=Math.hypot(body.x()-x,body.y()-y);
            if(distance<=radius&&(nearest==null||distance<best||(distance==best&&body.id()<nearest.id()))) {
                nearest=body;best=distance;
            }
        }
        return Optional.ofNullable(nearest);
    }
    public double nutrientsAt(double x,double y){double radius=SeasonEffects.nutrientRadius()*SeasonEffects.nutrientRadius();for(var c:bodies)if(c.energyValue()>0&&c.remaining()<SeasonEffects.carcassSeconds()&&(c.x()-x)*(c.x()-x)+(c.y()-y)*(c.y()-y)<=radius)return SeasonEffects.nutrientBoost();for(var n:nutrients)if((n.x()-x)*(n.x()-x)+(n.y()-y)*(n.y()-y)<=radius)return SeasonEffects.nutrientBoost();return 0;}
    public void update(double dt,TerrainGenerator terrain,SeasonEffects effects) {
        for(int i=nutrients.size()-1;i>=0;i--){var n=nutrients.get(i);if(n.remaining()<=dt)nutrients.remove(i);else nutrients.set(i,new SaveData.NutrientData(n.x(),n.y(),n.remaining()-dt));}
        for(var c:bodies)if(c.energyValue()>0){c.update(dt,terrain.tileAt((int)c.x(),(int)c.y()).temperature(),effects);if(c.remaining()==0){if(nutrients.size()>=SeasonEffects.carcassCap())nutrients.removeFirst();nutrients.add(new SaveData.NutrientData(c.x(),c.y(),SeasonEffects.nutrientSeconds()));}}
        bodies.removeIf(c->c.energyValue()==0);
    }
    public SaveData.EcologyData snapshot(){return new SaveData.EcologyData(nextId,bodies.stream().map(Carcass::snapshot).toList(),nutrients);}
    public static CarcassSystem restore(SaveData.EcologyData data){var s=new CarcassSystem();if(data==null)return s;if(data.nextId()<1||data.bodies().size()>SeasonEffects.carcassCap()||data.nutrients().size()>SeasonEffects.carcassCap())throw new IllegalArgumentException("Invalid ecology");s.nextId=data.nextId();var ids=new HashSet<Long>();for(var c:data.bodies()){if(c.id()>=s.nextId||!ids.add(c.id()))throw new IllegalArgumentException("Invalid carcass ID");s.bodies.add(new Carcass(c));}for(var n:data.nutrients()){if(!Double.isFinite(n.x())||!Double.isFinite(n.y())||n.x()<0||n.y()<0||n.x()>=4096||n.y()>=4096||!Double.isFinite(n.remaining())||n.remaining()<=0||n.remaining()>SeasonEffects.nutrientSeconds())throw new IllegalArgumentException("Invalid nutrient patch");s.nutrients.add(n);}return s;}
}
