package com.ecosphere.desktop;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.ui.GameUi;
import com.ecosphere.ui.WorldInteractionController;
import com.ecosphere.ui.SimulationControls;
import com.ecosphere.sim.Simulation;
import com.ecosphere.sim.SaveService;
import com.ecosphere.sim.SimulationRunner;
import com.ecosphere.ui.WorldActions;
import com.ecosphere.view.AnimatedEntityRenderer;
import java.util.Random;
import com.ecosphere.view.CameraController;
import com.ecosphere.view.MapRenderer;
import com.ecosphere.view.VisualSettings;
import com.ecosphere.view.DecorationLayer;
import com.ecosphere.view.DayNightLighting;
import com.ecosphere.view.WeatherRenderer;
import com.ecosphere.sim.WorldClock;
import com.ecosphere.view.Minimap;
import com.ecosphere.view.DemoTour;
import com.ecosphere.world.ChunkManager;

/** Demonstrates lifecycle polymorphism and composition by wiring the core, view, and UI modules. */
public final class EcoSphereApplication extends ApplicationAdapter {
    private static final int WORLD_SIZE = 4096;
    private long seed;
    private final boolean demoMode;
    private final DemoTour tour=new DemoTour();
    private final SaveService saves;
    private java.util.List<SaveService.SlotInfo> slots=java.util.List.of();
    private final java.util.ArrayDeque<Runnable> pendingActions=new java.util.ArrayDeque<>();
    private boolean discardNextDelta;
    private int selectedSlot=1;
    private final WorldActions actions=new WorldActions() {
        @Override public void save(int slot) { selectedSlot=slot;pendingActions.add(()->saveSlot(slot)); }
        @Override public void load(int slot) { selectedSlot=slot;pendingActions.add(()->loadSlot(slot)); }
        @Override public void newWorld(String seedText) { pendingActions.add(()->startWorld(seedText)); }
        @Override public java.util.List<SaveService.SlotInfo> slots() { return slots; }
        @Override public int selectedSlot() { return selectedSlot; }
    };
    private final OrthographicCamera camera = new OrthographicCamera();
    private ChunkManager chunks;
    private CameraController controls;
    private MapRenderer renderer;
    private final VisualSettings visuals=new VisualSettings();
    private final DayNightLighting lighting=new DayNightLighting(visuals);
    private DecorationLayer decorations;
    private GameUi ui;
    private WorldInteractionController worldTools;
    private Minimap minimap;
    private Simulation simulation;
    private SimulationRunner runner;
    private final java.util.concurrent.atomic.AtomicReference<java.util.List<SaveService.SlotInfo>> slotUpdate=new java.util.concurrent.atomic.AtomicReference<>();
    private long consumed=-1;
    private long consumedEvents;
    private final java.util.concurrent.ConcurrentLinkedQueue<String> messages=new java.util.concurrent.ConcurrentLinkedQueue<>();
    private final java.util.concurrent.atomic.AtomicReference<com.ecosphere.sim.SaveData> replacement=new java.util.concurrent.atomic.AtomicReference<>();
    private AnimatedEntityRenderer entityRenderer;
    private WeatherRenderer weatherRenderer;

    public EcoSphereApplication(long seed) {
        this(seed,new SaveService());
    }
    public EcoSphereApplication(long seed,boolean demo) { this(seed,new SaveService(),demo); }
    /** Allows an isolated save directory for launch checks without touching real player slots. */
    public EcoSphereApplication(long seed,SaveService saves) { this(seed,saves,false); }
    public EcoSphereApplication(long seed,SaveService saves,boolean demo) { this.seed=demo?42:seed;this.demoMode=demo;this.saves=java.util.Objects.requireNonNull(saves); }

    @Override
    public void create() {
        slots=saves.slots();Simulation initial=new Simulation(seed);initial.populate();installWorld(initial);
    }
    private void installWorld(Simulation replacement) {
        long replacementSeed=replacement.seed();
        if(runner!=null)runner.close();
        disposeWorld();
        runner=new SimulationRunner(replacement);
        simulation=Simulation.restore(runner.latest().state());simulation.attachCommands(runner::submit);seed=replacementSeed;
        consumed=-1;consumedEvents=0;runner.start();
        TerrainGenerator terrain=simulation.terrain();chunks=simulation.chunks();camera.zoom=1;
        entityRenderer = new AnimatedEntityRenderer(simulation);
        weatherRenderer = new WeatherRenderer(simulation,visuals,seed);
        controls = new CameraController(camera, WORLD_SIZE, chunks.maxChunks());
        controls.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        renderer = new MapRenderer(chunks,terrain,seed,WORLD_SIZE,visuals);
        decorations=new DecorationLayer(renderer.textureCache(),visuals);

        minimap = new Minimap(terrain, WORLD_SIZE, controls);
        minimap.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        worldTools=new WorldInteractionController(simulation,camera,controls);
        ui=new GameUi(simulation,worldTools,new InputMultiplexer(tour,visuals,new SimulationControls(simulation),entityRenderer),actions);
        ui.resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        tour.stop();
        if(demoMode){var start=tour.start();controls.moveTo(start.x(),start.y());ui.showPopulationGraph(true);ui.showMessage("Demo: C camera tour, G graph, H help");}
        worldTools.setBlocked((x,y)->ui.blocksPointer(x,y) || minimap.hitTest(x,y));
        Gdx.input.setInputProcessor(new InputMultiplexer(ui,minimap,controls,worldTools));
    }

    @Override
    public void render() {
        boolean actionFrame=!pendingActions.isEmpty();
        if(actionFrame)pendingActions.removeFirst().run();
        float delta=actionFrame||discardNextDelta ? 0 : Gdx.graphics.getDeltaTime();discardNextDelta=actionFrame;
        if(!ui.blocksCameraKeyboard())controls.update(delta);
        var requested=replacement.getAndSet(null);
        if(requested!=null)installWorld(Simulation.restore(requested));
        var published=runner.latest();
        if(published.sequence()!=consumed) {
            var copy=Simulation.restore(published.state());
            simulation.refreshPresentation(copy,published.events().subList((int)Math.clamp(consumedEvents-published.eventOffset(),0,published.events().size()),published.events().size()),published.publishedNanos(),published.averageMillis(),published.maximumMillis());
            consumedEvents=published.eventOffset()+published.events().size();runner.acknowledge(consumedEvents);consumed=published.sequence();
        }
        var updatedSlots=slotUpdate.getAndSet(null);if(updatedSlots!=null)slots=updatedSlots;
        String message;while((message=messages.poll())!=null)ui.showMessage(message);
        if(simulation.lodEnabled())simulation.configureLod(true,camera.position.x,camera.position.y,600);
        if(tour.active()){worldTools.setFollowing(false);var point=tour.update(delta);controls.follow(point.x(),point.y());}
        else worldTools.updateFollow();
        ScreenUtils.clear(0.02f, 0.12f, 0.06f, 1f);
        var light=lighting.at(WorldClock.getInstance().dayFraction());
        renderer.render(camera,delta,light);
        worldTools.renderWorld();
        entityRenderer.render(camera,delta,decorations,light);
        weatherRenderer.render(camera,delta);
        minimap.render(camera);
        ui.render(delta,seed,camera,chunks.loadedChunkCount(),renderer.visibleChunkCount());
        Gdx.graphics.setTitle("EcoSphere | FPS: " + Gdx.graphics.getFramesPerSecond());
    }

    @Override
    public void resize(int width, int height) {
        if (ui != null) { ui.resize(width,height); }
        if (controls != null) { controls.resize(width, height); }
        if (minimap != null && width > 0 && height > 0) { minimap.resize(width, height); }
    }

    private void saveSlot(int slot) {
        runner.submit(owned->{try{saves.save(slot,owned);slotUpdate.set(saves.slots());messages.add("Saved slot "+slot);}catch(Exception error){messages.add(error.getMessage());}});
    }
    private void loadSlot(int slot) {
        runner.submit(owned->{try{replacement.set(saves.load(slot).snapshot("2026-01-01T00:00:00Z"));runner.close();messages.add("Loaded slot "+slot);}catch(Exception error){owned.activateClock();messages.add(error.getMessage());}});
    }
    private void startWorld(String text) {
        runner.submit(owned->{try{var next=new Simulation(Long.parseLong(text.trim()));next.populate();replacement.set(next.snapshot("2026-01-01T00:00:00Z"));runner.close();messages.add("New world");}catch(Exception error){owned.activateClock();messages.add("Could not start world: "+error.getMessage());}});
    }
    private void disposeWorld() {
        Gdx.input.setInputProcessor(null);
        if(minimap!=null)minimap.dispose();if(ui!=null)ui.dispose();if(worldTools!=null)worldTools.dispose();
        if(decorations!=null)decorations.dispose();if(renderer!=null)renderer.dispose();
        if(entityRenderer!=null)entityRenderer.dispose();if(weatherRenderer!=null)weatherRenderer.dispose();if(chunks!=null)chunks.clear();
    }
    @Override public void dispose() { pendingActions.clear();if(runner!=null)runner.close();disposeWorld(); }
}
