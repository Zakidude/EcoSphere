package com.ecosphere.view;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.entity.AnimalState;
import com.ecosphere.sim.Simulation;
import java.util.*;

/** Demonstrates composition of atlas animation, Observer presentation state, and SpriteBatch drawing. */
public final class AnimatedEntityRenderer extends InputAdapter implements Disposable {
    private final SocialDebugRenderer socialDebug=new SocialDebugRenderer();
    public void acceptSnapshot(com.ecosphere.sim.SaveData data) { model.acceptSnapshot(data.entities());socialDebug.acceptSnapshot(data); }
    private final VisualSettings settings;
    /** Encapsulates a depth-sorted draw command shared by creature and decoration presentations. */
    private record DepthItem(double y,long id,Runnable draw) { }
    private final SpriteSheetLoader sprites=new SpriteSheetLoader();
    private final SpriteBatch batch=new SpriteBatch();
    private final Simulation simulation;
    private final EntityAnimationModel model;
    private boolean effects=true;
    public AnimatedEntityRenderer(Simulation simulation) {
        this(simulation,new VisualSettings());
    }
    public AnimatedEntityRenderer(Simulation simulation,VisualSettings settings) {
        this.simulation=simulation;this.settings=settings;
        model=new EntityAnimationModel(simulation,species->sprites.animation(species,AnimalState.DEAD).getAnimationDuration());
    }
    public void render(OrthographicCamera camera,float realDelta,DecorationLayer decorations,DayNightLighting.Light light) {
        float animationDelta=simulation.isPaused() ? 0 : (float)(realDelta*simulation.speed());
        var frames=model.frames(simulation.interpolationAlpha(),animationDelta,realDelta);
        frames.removeIf(frame->!camera.frustum.boundsInFrustum((float)frame.x(),(float)frame.y(),0,
                (float)frame.size()*settings.entityScale(frame.species())*2.5f,(float)frame.size()*settings.entityScale(frame.species())*2.5f,0));
        var items=new ArrayList<DepthItem>();
        for(var frame:frames)items.add(new DepthItem(frame.y(),frame.id(),()->draw(camera,frame,light)));
        for(var prop:decorations.visible(camera))items.add(new DepthItem(prop.y(),-prop.id()-1,()->decorations.draw(batch,prop,light)));
        items.sort(Comparator.comparingDouble(DepthItem::y).reversed().thenComparingLong(DepthItem::id));
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        try {
            for(var item:items) { item.draw().run(); }
        } finally { batch.setColor(1,1,1,1); batch.end(); }
        socialDebug.render(camera);
    }
    private void draw(OrthographicCamera camera,EntityAnimationModel.Frame frame,DayNightLighting.Light light) {
        float x=(float)frame.x(),y=(float)frame.y(),size=(float)frame.size()*settings.entityScale(frame.species());
        if(camera.zoom>=settings.dotZoom()) {
            int color=frame.color();
            batch.setColor(((color>>16)&255)/255f*light.entityRed(),((color>>8)&255)/255f*light.entityGreen(),(color&255)/255f*light.entityBlue(),frame.opacity());
            float diameter=Math.max(size*.65f,settings.minimumDotPixels()*camera.viewportHeight*camera.zoom/Gdx.graphics.getHeight());
            batch.draw(sprites.utility("dot"),x-diameter/2,y-diameter/2,diameter,diameter);
            return;
        }
        if(effects) {
            batch.setColor(1,1,1,frame.opacity());
            batch.draw(sprites.utility("shadow"),x-size*.9f,y-size*.18f,size*1.8f,size*.55f);
        }
        var animation=sprites.animation(frame.species(),frame.state());
        TextureRegion image=animation.getKeyFrame(frame.time());
        float width=size*(frame.animal() ? 2f : 1.4f);
        float height=width*image.getRegionHeight()/image.getRegionWidth();
        float bob=frame.animal() && frame.moving() && frame.state()!=AnimalState.DEAD
                ? (float)Math.abs(Math.sin(frame.time()*Math.PI/animation.getFrameDuration()))*size*.06f : 0;
        batch.setColor(frame.animal()?light.entityRed():light.red(),frame.animal()?light.entityGreen():light.green(),frame.animal()?light.entityBlue():light.blue(),frame.opacity());
        // Negative width mirrors this draw only; shared atlas regions are never flipped/mutated.
        batch.draw(image,frame.left() ? x+width/2 : x-width/2,y-height*.16f+bob,frame.left() ? -width : width,height);
        float iconAlpha=iconOpacity(camera.zoom);
        if(effects && frame.animal() && frame.state()!=AnimalState.DEAD && iconAlpha>0) {
            List<PlaceholderSprites.Icon> icons=new ArrayList<>(3);
            if(frame.state()==AnimalState.HUNTING) { icons.add(PlaceholderSprites.Icon.HUNTING); }
            if(frame.state()==AnimalState.FLEEING) { icons.add(PlaceholderSprites.Icon.FLEEING); }
            if(frame.state()==AnimalState.SLEEPING) { icons.add(PlaceholderSprites.Icon.SLEEPING); }
            if(frame.state()==AnimalState.DRINKING) { icons.add(PlaceholderSprites.Icon.DRINKING); }
            if(frame.hungry()) { icons.add(PlaceholderSprites.Icon.HUNGRY); }
            if(frame.state()==AnimalState.EATING) { icons.add(PlaceholderSprites.Icon.EATING); }
            if(frame.baby()) { icons.add(PlaceholderSprites.Icon.BABY); }
            float iconSize=Math.max(size*.7f,.55f);
            batch.setColor(1,1,1,iconAlpha*frame.opacity());
            for(int i=0;i<icons.size();i++) {
                batch.draw(sprites.utility("icon/"+icons.get(i).name().toLowerCase(Locale.ROOT)),
                        x+(i-icons.size()/2f)*iconSize,y+height*(frame.state()==AnimalState.SLEEPING?.28f:.85f)+bob,iconSize,iconSize);
            }
        }
    }
    public static float iconOpacity(float zoom) { return Math.clamp((1.1f-zoom)/.55f,0,1); }
    @Override public boolean keyDown(int keycode) {
        if(keycode==Input.Keys.V){socialDebug.toggle();return true;}
        if(keycode!=Input.Keys.T) { return false; }
        effects=!effects; return true;
    }
    @Override public void dispose() { model.close(); batch.dispose(); sprites.dispose();socialDebug.dispose(); }
}
