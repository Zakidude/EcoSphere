package com.ecosphere.ui;
import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.entity.LivingThing;
import com.ecosphere.sim.Simulation;
import com.ecosphere.sim.disaster.*;
import com.ecosphere.species.SpeciesType;
import com.ecosphere.view.CameraController;
import java.util.function.BiPredicate;
/** Demonstrates encapsulation of selection and map tool commands, separate from Scene2D controls. */
public final class WorldInteractionController extends InputAdapter implements Disposable {
    /** Demonstrates a closed set of interaction modes. */
    public enum Tool { SELECT, SPAWN, REMOVE, WILDFIRE, METEOR }
    private final Simulation simulation;
    private final OrthographicCamera camera;
    private final CameraController cameraControls;
    private final ShapeRenderer shapes=new ShapeRenderer();
    private LivingThing selected;
    private Tool tool=Tool.SELECT;
    private SpeciesType spawnSpecies=SpeciesType.RABBIT;
    private boolean following;
    private String message="Left-click an entity to inspect it.";
    private BiPredicate<Integer,Integer> blocked=(x,y)->false;
    public WorldInteractionController(Simulation simulation,OrthographicCamera camera,CameraController cameraControls) {
        this.simulation=simulation;this.camera=camera;this.cameraControls=cameraControls;
    }
    public void setBlocked(BiPredicate<Integer,Integer> blocked) { this.blocked=blocked; }
    public void setTool(Tool tool) { this.tool=tool;if(tool!=Tool.SELECT)following=false;message=tool==Tool.SPAWN ? "Click valid terrain to spawn "+spawnSpecies : "Tool: "+tool; }
    public Tool tool() { return tool; }
    public void setSpawnSpecies(SpeciesType species) { spawnSpecies=species; }
    public SpeciesType spawnSpecies() { return spawnSpecies; }
    public LivingThing selected() { if(selected!=null && simulation.isPresentation())selected=simulation.entityById(selected.id());if(selected!=null && !selected.isAlive())clearSelection();return selected; }
    public boolean following() { return following; }
    public void setFollowing(boolean follow) { following=follow && selected()!=null; }
    public String message() { return message; }
    public void clearSelection() { selected=null;following=false; }
    public void updateFollow() {
        LivingThing entity=selected();
        if(following && entity!=null)cameraControls.follow((float)entity.interpolatedX(simulation.interpolationAlpha()),(float)entity.interpolatedY(simulation.interpolationAlpha()));
    }
    private double worldX(int screenX) { return camera.position.x+((double)screenX/Gdx.graphics.getWidth()-.5)*camera.viewportWidth*camera.zoom; }
    private double worldY(int screenY) { return camera.position.y+(.5-(double)screenY/Gdx.graphics.getHeight())*camera.viewportHeight*camera.zoom; }
    private double selectionRadius() { return Math.max(1,6*camera.viewportHeight*camera.zoom/Gdx.graphics.getHeight()); }
    @Override public boolean touchDown(int screenX,int screenY,int pointer,int button) {
        if(button!=Input.Buttons.LEFT || blocked.test(screenX,screenY))return false;
        double x=worldX(screenX),y=worldY(screenY);
        switch(tool) {
            case SELECT -> { selected=simulation.findNearest(x,y,selectionRadius()).orElse(null);if(selected==null)following=false;message=selected==null ? "No entity here." : "Selected "+selected.species()+" #"+selected.id(); }
            case SPAWN -> message=simulation.requestSpawn(spawnSpecies,x,y) ? "Spawned "+spawnSpecies : "Invalid habitat, world edge, or population cap.";
            case WILDFIRE, METEOR -> {
                if(x>=0 && y>=0 && x<4096 && y<4096) {
                    simulation.triggerDisaster(tool==Tool.WILDFIRE ? new Wildfire(simulation,x,y) : new Meteor(simulation,x,y));
                    String triggered=tool.name();setTool(Tool.SELECT);message=triggered+" triggered.";
                }
            }
            case REMOVE -> {
                var target=simulation.findNearest(x,y,selectionRadius());
                if(target.isPresent()) { simulation.remove(target.get());if(target.get()==selected)clearSelection();message="Removed "+target.get().species(); }
                else message="No entity to remove.";
            }
        }
        return true;
    }
    public void renderWorld() {
        shapes.setProjectionMatrix(camera.combined);shapes.begin(ShapeRenderer.ShapeType.Line);
        LivingThing entity=selected();
        if(entity!=null) {
            float x=(float)entity.interpolatedX(simulation.interpolationAlpha()),y=(float)entity.interpolatedY(simulation.interpolationAlpha());
            float radius=(float)Math.max(entity.size()*.8,selectionRadius()*.65);
            shapes.setColor(1,.88f,.25f,1);shapes.ellipse(x-radius,y-radius*.45f,radius*2,radius*.9f,40);
        }
        int mouseX=Gdx.input.getX(),mouseY=Gdx.input.getY();
        if(tool!=Tool.SELECT && tool!=Tool.REMOVE && !blocked.test(mouseX,mouseY)) {
            double x=worldX(mouseX),y=worldY(mouseY);boolean valid=tool==Tool.SPAWN ? simulation.canSpawn(spawnSpecies,x,y) : x>=0 && y>=0 && x<4096 && y<4096;
            shapes.setColor(valid ? .35f : 1,valid ? .95f : .2f,.3f,1);
            float radius=(float)(tool==Tool.METEOR ? com.ecosphere.sim.WeatherEffects.meteorRadius() : tool==Tool.WILDFIRE ? com.ecosphere.sim.WeatherEffects.fireInitialRadius() : selectionRadius());shapes.circle((float)x,(float)y,radius,24);
            shapes.line((float)x-radius,(float)y,(float)x+radius,(float)y);shapes.line((float)x,(float)y-radius,(float)x,(float)y+radius);
        }
        shapes.end();
    }
    @Override public void dispose() { shapes.dispose(); }
}
