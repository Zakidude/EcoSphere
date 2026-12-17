package com.ecosphere.behavior;

import com.ecosphere.entity.Animal;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.sim.SaveData;
import com.ecosphere.world.TerrainSurface;
import java.util.Objects;

/** Demonstrates Decorator composition: every movement result gains deterministic terrain probes and recovery. */
public final class ObstacleAvoidance implements SteeringProcessor {
    private static final double PROBE_STEP=.5,LOOK_SECONDS=.2,MIN_LOOK=.75;
    private static final double STUCK_SECONDS=2,MIN_PROGRESS=.5,GOAL_PROGRESS=.25;
    private static final double DETOUR_SECONDS=2,IGNORE_SECONDS=4,CORNER_REST=.5;
    private static final double[] ANGLES={0,Math.PI/6,-Math.PI/6,Math.PI/3,-Math.PI/3,
        Math.PI/2,-Math.PI/2,Math.PI*2/3,-Math.PI*2/3,Math.PI*5/6,-Math.PI*5/6,Math.PI};
    private final SteeringProcessor wrapped;
    private boolean initialized;
    private double anchorX,anchorY,window,goalBest=Double.MAX_VALUE,goalWait,escapeX,escapeY,escapeTime,ignoreTime;
    private long goalId,ignoredId;
    public ObstacleAvoidance(SteeringProcessor wrapped) { this.wrapped=Objects.requireNonNull(wrapped); }
    public boolean ignores(long id) { return ignoreTime>0 && id==ignoredId; }
    @Override public Steering apply(Animal self,TerrainGenerator terrain,Steering desired,double dt) {
        if(!Double.isFinite(dt)||dt<0)throw new IllegalArgumentException("Invalid avoidance timestep");
        desired=Objects.requireNonNull(wrapped.apply(self,terrain,desired,dt));
        ignoreTime=Math.max(0,ignoreTime-dt);escapeTime=Math.max(0,escapeTime-dt);
        if(!initialized){initialized=true;anchorX=self.x();anchorY=self.y();}
        if(desired.speedFactor()==0 || Math.hypot(desired.dx(),desired.dy())==0)return desired;
        window+=dt;boolean stuck=false;
        if(window>=STUCK_SECONDS) {
            stuck=Math.hypot(self.x()-anchorX,self.y()-anchorY)<MIN_PROGRESS;
            window=0;anchorX=self.x();anchorY=self.y();
        }
        long target=self.navigationTargetId();
        if(target!=0) {
            double distance=self.navigationTargetDistance();
            if(target!=goalId || distance<goalBest-GOAL_PROGRESS){goalId=target;goalBest=distance;goalWait=0;}
            else goalWait+=dt;
            stuck|=goalWait>=STUCK_SECONDS;
        } else {goalId=0;goalWait=0;goalBest=Double.MAX_VALUE;}
        if(stuck){ignoredId=target;ignoreTime=IGNORE_SECONDS;goalWait=0;escapeTime=0;}
        double length=Math.hypot(desired.dx(),desired.dy());double dx=desired.dx()/length,dy=desired.dy()/length;
        if(escapeTime>0){double ex=escapeX-self.x(),ey=escapeY-self.y(),distance=Math.hypot(ex,ey);
            if(distance<=Math.max(MIN_PROGRESS,self.speed()*desired.speedFactor()*dt))escapeTime=0;
            else {dx=ex/distance;dy=ey/distance;}}
        double look=Math.max(MIN_LOOK,self.speed()*desired.speedFactor()*Math.max(LOOK_SECONDS,dt));
        double best=-1,bestX=0,bestY=0,bestOpen=0;
        int side=(self.id()&1)==0 ? 1 : -1;
        for(int i=0;i<5 && !stuck;i++) {
            double angle=ANGLES[i]*side,c=Math.cos(angle),s=Math.sin(angle);
            double x=dx*c-dy*s,y=dx*s+dy*c;
            if(clearance(self,terrain,self.x(),self.y(),x,y,look)>=look-1e-9)return new Steering(x,y,desired.speedFactor());
        }
        double detourLook=Math.max(look,self.speed()*desired.speedFactor()*DETOUR_SECONDS);
        for(int i=0;i<ANGLES.length+4;i++) {
            double x,y;
            if(i<ANGLES.length){double angle=ANGLES[i]*side,c=Math.cos(angle),s=Math.sin(angle);x=dx*c-dy*s;y=dx*s+dy*c;}
            else {int cardinal=i-ANGLES.length;x=cardinal==0?1:cardinal==1?-1:0;y=cardinal==2?1:cardinal==3?-1:0;}
            double open=clearance(self,terrain,self.x(),self.y(),x,y,detourLook);
            double score=open+(stuck && x*dx+y*dy<=0 ? look : 0);
            if(open>=Math.min(PROBE_STEP,look) && score>best){best=score;bestX=x;bestY=y;bestOpen=open;}
        }
        if(best<0 || bestOpen<MIN_LOOK){self.restAtObstacle(CORNER_REST);return new Steering(0,0,0);}
        escapeX=self.x()+bestX*bestOpen;escapeY=self.y()+bestY*bestOpen;escapeTime=DETOUR_SECONDS;
        return new Steering(bestX,bestY,desired.speedFactor());
    }
    private static double clearance(Animal self,TerrainGenerator terrain,double x,double y,double dx,double dy,double distance) {
        double last=0;
        for(double step=Math.min(PROBE_STEP,distance);;step=Math.min(distance,step+PROBE_STEP)) {
            if(!self.canTraverse(terrain,x+dx*step,y+dy*step))return last;
            last=step;if(step>=distance)return distance;
        }
    }
    public static boolean walkable(TerrainGenerator terrain,double x,double y) {
        if(x<0||y<0||x>=4096||y>=4096)return false;
        TerrainSurface surface=terrain.surfaceAt((int)Math.floor(x),(int)Math.floor(y));
        return surface!=TerrainSurface.WATER&&surface!=TerrainSurface.MOUNTAIN;
    }
    public SaveData.AvoidanceData snapshot() {
        return new SaveData.AvoidanceData(initialized,anchorX,anchorY,window,goalId,goalBest,goalWait,escapeX,escapeY,escapeTime,ignoredId,ignoreTime);
    }
    public void restore(SaveData.AvoidanceData data) {
        Objects.requireNonNull(data);
        for(double v:new double[]{data.anchorX(),data.anchorY(),data.window(),data.goalBest(),data.goalWait(),data.escapeX(),data.escapeY(),data.escapeTime(),data.ignoreTime()})
            if(!Double.isFinite(v))throw new IllegalArgumentException("Invalid avoidance state");
        if(data.goalBest()<0||data.anchorX()<0||data.anchorY()<0||data.anchorX()>=4096||data.anchorY()>=4096||data.escapeX()<0||data.escapeY()<0||data.escapeX()>=4096||data.escapeY()>=4096||data.window()<0||data.window()>STUCK_SECONDS||data.goalWait()<0||data.escapeTime()<0||data.escapeTime()>DETOUR_SECONDS||data.ignoreTime()<0||data.ignoreTime()>IGNORE_SECONDS||data.goalId()<0||data.ignoredId()<0)throw new IllegalArgumentException("Invalid avoidance timers");
        initialized=data.initialized();anchorX=data.anchorX();anchorY=data.anchorY();window=data.window();goalId=data.goalId();goalBest=data.goalBest();goalWait=data.goalWait();
        escapeX=data.escapeX();escapeY=data.escapeY();escapeTime=data.escapeTime();ignoredId=data.ignoredId();ignoreTime=data.ignoreTime();
    }
}
