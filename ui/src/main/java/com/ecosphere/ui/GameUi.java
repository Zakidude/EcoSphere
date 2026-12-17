package com.ecosphere.ui;
import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.ecosphere.sim.Simulation;
import java.util.*;
/** Demonstrates composition of Scene2D panels and an input boundary that captures complete UI gestures. */
public final class GameUi extends InputAdapter implements Disposable {
    private final Simulation simulation;
    private final InputProcessor shortcuts;
    private final WorldInteractionController tools;
    private final Stage stage=new Stage(new ScreenViewport());
    private final Skin skin=GeneratedSkin.create();
    private final InspectorPanel inspector;
    private final ControlPanel controls;
    private final StatsPanel stats;
    private final PopulationGraph graph;
    private final Window help;
    private final Label status;
    private final WorldActions worldActions;
    private final Table notice=new Table();
    private final Label noticeText;
    private float noticeSeconds;
    private final Set<Integer> captured=new HashSet<>();
    public GameUi(Simulation simulation,WorldInteractionController tools) { this(simulation,tools,new SimulationControls(simulation)); }
    public GameUi(Simulation simulation,WorldInteractionController tools,InputProcessor shortcuts) {
        this(simulation,tools,shortcuts,null);
    }
    public GameUi(Simulation simulation,WorldInteractionController tools,InputProcessor shortcuts,WorldActions actions) {
        worldActions=actions;
        this.shortcuts=shortcuts;
        this.simulation=simulation;this.tools=tools;stage.getRoot().setTouchable(Touchable.childrenOnly);
        inspector=new InspectorPanel(skin,simulation,tools);controls=new ControlPanel(skin,simulation,tools,actions);
        stats=new StatsPanel(skin,simulation);graph=new PopulationGraph(skin,simulation);graph.setVisible(false);
        status=new Label("",skin);status.setTouchable(Touchable.disabled);
        stage.addActor(inspector);stage.addActor(controls);stage.addActor(stats);stage.addActor(graph);stage.addActor(status);
        noticeText=new Label("",skin);noticeText.setWrap(true);notice.setBackground(skin.getDrawable("panel"));notice.pad(8);notice.add(noticeText).grow();
        notice.setTouchable(Touchable.disabled);notice.setVisible(false);stage.addActor(notice);
        help=new Window("KEYS & TOOLS [H]",skin);help.setMovable(false);help.setModal(true);help.pad(18);
        Label text=new Label("WASD / arrows - smooth camera pan\nWheel - cursor zoom (0.25 to 2)\nRight / middle drag - camera pan\nLeft click - select / active tool\nEsc - clear selection and follow\nF - toggle follow selected\nG - population graph (Animals/Plants, Log)\nC - start / stop camera tour\nTAB - controls panel\nH - this help window\nM - minimap\nB - minimap population dots\nT - icons and shadows\nV - vision circle and herd/pack links\nN - day/night lighting\nF3 - terrain quality High / Low\nL - toggle simulation LOD\nF5 / F9 - quick save / load slot 1\nSPACE - pause / play\n[ / ] - halve / double speed\nMinimap click / drag - navigate\n\nSpawn: choose species, then click map.\nGreen cursor = valid; red = invalid.\nRemove uses the same nearby selection.\nScroll Inspector/Stats for all fields.\nDisasters: scroll Controls; click map for\nWildfire / Meteor. Force Auto restores weather.\nSave / Load and New World: scroll Controls.\nRandom fills a seed; New World starts it.\nBirths include the starting population.",skin);
        ScrollPane helpScroll=new ScrollPane(text,skin);helpScroll.setScrollingDisabled(true,false);help.add(helpScroll).grow().row();TextButton close=new TextButton("Close help [H]",skin);help.add(close).growX().height(30).padTop(12);
        close.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ClickListener(){@Override public void clicked(InputEvent event,float x,float y){help.setVisible(false);}});
        help.setVisible(false);stage.addActor(help);
    }
    public void resize(int width,int height) {
        if(width<=0 || height<=0)return;
        stage.getViewport().update(width,height,true);
        inspector.setBounds(12,height-348,250,300);
        controls.setBounds(12,height-628,250,268);
        stats.setBounds(width-246,height-340,234,292);
        graph.setBounds(278,16,Math.min(600,width-538),228);
        status.setBounds(12,height-38,width-24,28);
        notice.setBounds(278,height-108,width-538,60);
        help.setBounds((width-450)/2f,(height-560)/2f,450,560);
    }
    public void render(float dt,long seed,OrthographicCamera camera,int loaded,int visible) {
        inspector.refresh();controls.refresh(camera.position.x,camera.position.y);stats.refresh(camera.position.x,camera.position.y);
        noticeSeconds=Math.max(0,noticeSeconds-dt);notice.setVisible(noticeSeconds>0);
        status.setText(String.format(Locale.ROOT,"EcoSphere  |  Seed %d  |  %.0f, %.0f  |  Chunks %d / %d visible  |  %.1fx%s  |  H help",seed,camera.position.x,camera.position.y,loaded,visible,simulation.speed(),simulation.isPaused()?" PAUSED":""));
        status.setText(status.getText()+String.format(Locale.ROOT," | Tick %.1f/%.1f ms | Snapshot %.0f ms | %d FPS",simulation.averageTickMillis(),simulation.maximumTickMillis(),simulation.snapshotAgeMillis(),Gdx.graphics.getFramesPerSecond()));
        stage.act(Math.min(dt,.1f));stage.draw();
    }
    public boolean blocksCameraKeyboard() { return help.isVisible() || stage.getKeyboardFocus()!=null; }
    public void showPopulationGraph(boolean visible) { graph.setVisible(visible); }
    public void showMessage(String message) { noticeText.setText(message);noticeSeconds=6;notice.setVisible(true); }
    public boolean blocksPointer(int x,int y) {
        Vector2 point=stage.screenToStageCoordinates(new Vector2(x,y));
        return stage.hit(point.x,point.y,true)!=null;
    }
    @Override public boolean touchDown(int x,int y,int pointer,int button) {
        if(!blocksPointer(x,y)) { stage.setKeyboardFocus(null);stage.setScrollFocus(null);return false; }
        captured.add(pointer);stage.touchDown(x,y,pointer,button);return true;
    }
    @Override public boolean touchDragged(int x,int y,int pointer) {
        if(!captured.contains(pointer))return false;stage.touchDragged(x,y,pointer);return true;
    }
    @Override public boolean touchUp(int x,int y,int pointer,int button) {
        if(!captured.remove(pointer))return false;stage.touchUp(x,y,pointer,button);return true;
    }
    @Override public boolean touchCancelled(int x,int y,int pointer,int button) {
        if(!captured.remove(pointer))return false;stage.touchCancelled(x,y,pointer,button);return true;
    }
    @Override public boolean mouseMoved(int x,int y) { stage.mouseMoved(x,y);return blocksPointer(x,y); }
    @Override public boolean scrolled(float amountX,float amountY) {
        if(!blocksPointer(Gdx.input.getX(),Gdx.input.getY()))return false;
        stage.scrolled(amountX,amountY);return true;
    }
    @Override public boolean keyDown(int keycode) {
        switch(keycode) {
            case Input.Keys.F5 -> { if(worldActions!=null)worldActions.save(1); }
            case Input.Keys.F9 -> { if(worldActions!=null)worldActions.load(1); }
            case Input.Keys.ESCAPE -> { stage.keyDown(keycode);tools.clearSelection();help.setVisible(false); }
            case Input.Keys.F -> tools.setFollowing(!tools.following());
            case Input.Keys.G -> graph.setVisible(!graph.isVisible());
            case Input.Keys.TAB -> controls.setVisible(!controls.isVisible());
            case Input.Keys.H -> { help.setVisible(!help.isVisible());if(help.isVisible())help.toFront(); }
            default -> { return stage.keyDown(keycode) || shortcuts.keyDown(keycode); }
        }
        return true;
    }
    @Override public boolean keyUp(int keycode) { return stage.keyUp(keycode); }
    @Override public boolean keyTyped(char character) { return stage.keyTyped(character); }
    @Override public void dispose() { graph.dispose();stage.dispose();skin.dispose(); }
}
