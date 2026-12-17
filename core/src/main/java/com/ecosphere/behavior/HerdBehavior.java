package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
import com.ecosphere.sim.SaveData;
/** Demonstrates a social Strategy combining leader cohesion, local separation and leader alignment. */
public final class HerdBehavior implements BehaviorStrategy {
    @Override public Steering decide(Animal self,Perception perception,double dt) {
        var group=self.herd();if(group==null||group.leader()==null||group.leader()==self)return null;
        var leader=group.leader();double dx=leader.x()-self.x(),dy=leader.y()-self.y(),distance=Math.hypot(dx,dy),sx=0,sy=0;
        for(var peer:group.members())if(peer!=self&&peer.isAlive()) {
            double px=self.x()-peer.x(),py=self.y()-peer.y(),d=Math.hypot(px,py);
            if(d>0&&d<self.needs().spacing()){sx+=px/(d*d);sy+=py/(d*d);}
        }
        if(distance<=self.needs().spacing()&&Math.hypot(sx,sy)==0)return null;
        dx=(distance>0?dx/distance:0)*self.needs().cohesionWeight()+sx*self.needs().separationWeight()+group.headingX()*self.needs().alignmentWeight();
        dy=(distance>0?dy/distance:0)*self.needs().cohesionWeight()+sy*self.needs().separationWeight()+group.headingY()*self.needs().alignmentWeight();
        double norm=Math.hypot(dx,dy);return norm==0?null:new Steering(dx/norm,dy/norm,self.config().wanderFactor());
    }
    @Override public SaveData.BehaviorData snapshot() { return SaveData.BehaviorData.simple("HERD"); }
}
