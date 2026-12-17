package com.ecosphere.view;
import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.sim.SaveData;
import com.ecosphere.entity.AnimalState;
import com.ecosphere.species.*;
import java.util.*;
/** Demonstrates view/core separation: vision and leader links consume immutable snapshot data only. */
public final class SocialDebugRenderer implements Disposable {
    private final ShapeRenderer shapes=new ShapeRenderer();
    private Map<Long,SaveData.EntityData> animals=Map.of();
    private List<SaveData.GroupData> groups=List.of();
    private boolean visible;
    public void toggle() { visible=!visible; }
    public void acceptSnapshot(SaveData data) {
        var copy=new HashMap<Long,SaveData.EntityData>();for(var e:data.entities())if(e.animal()!=null)copy.put(e.id(),e);animals=Map.copyOf(copy);groups=data.social().groups();
    }
    public void render(OrthographicCamera camera) {
        if(!visible)return;
        shapes.setProjectionMatrix(camera.combined);shapes.begin(ShapeRenderer.ShapeType.Line);
        for(var group:groups) {
            var leader=animals.get(group.leaderId());if(leader==null)continue;
            shapes.setColor(group.kind()==SpeciesConfig.SocialKind.PACK?1:.35f,.8f,.55f,.7f);
            for(long id:group.members()){var member=animals.get(id);if(member!=null&&(camera.frustum.boundsInFrustum((float)member.x(),(float)member.y(),0,1,1,0)||camera.frustum.boundsInFrustum((float)leader.x(),(float)leader.y(),0,1,1,0)))shapes.line((float)leader.x(),(float)leader.y(),(float)member.x(),(float)member.y());}
        }
        Vector3 mouse=camera.unproject(new Vector3(Gdx.input.getX(),Gdx.input.getY(),0));
        var nearest=animals.values().stream().min(Comparator.comparingDouble((SaveData.EntityData e)->Math.hypot(e.x()-mouse.x,e.y()-mouse.y)).thenComparingLong(SaveData.EntityData::id));
        nearest.ifPresent(e->{var c=SpeciesConfig.forType(e.species());double scale=e.baby()&&e.age()<c.maturityAge()?c.babyScale()+(1-c.babyScale())*e.age()/c.maturityAge():1;
            double vision=c.vision()*scale*e.weather().effects().vision()*(e.animal().state()==AnimalState.SLEEPING?SpeciesConfig.needsFor(e.species()).sleepVisionMultiplier():1);
            shapes.setColor(.9f,.9f,1,.8f);shapes.circle((float)e.x(),(float)e.y(),(float)vision,64);});
        shapes.end();
    }
    @Override public void dispose() { shapes.dispose(); }
}
