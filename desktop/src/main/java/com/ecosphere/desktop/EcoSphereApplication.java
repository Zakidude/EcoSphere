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
import com.ecosphere.world.ChunkManager;

/** Demonstrates lifecycle polymorphism and composition by wiring the core, view, and UI modules. */
public final class EcoSphereApplication extends ApplicationAdapter {
    private static final int WORLD_SIZE = 4096;
    private final long seed;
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
    private AnimatedEntityRenderer entityRenderer;
    private WeatherRenderer weatherRenderer;

    public EcoSphereApplication(long seed) {
        this.seed = seed;
    }

    @Override
    public void create() {
        TerrainGenerator terrain = new TerrainGenerator(seed);
        chunks = new ChunkManager(terrain);
        simulation = new Simulation(terrain, chunks, new Random(seed));
        simulation.populate();
        entityRenderer = new AnimatedEntityRenderer(simulation);
        weatherRenderer = new WeatherRenderer(simulation,visuals,seed);
        controls = new CameraController(camera, WORLD_SIZE, chunks.maxChunks());
        controls.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        renderer = new MapRenderer(chunks,terrain,seed,WORLD_SIZE,visuals);
        decorations=new DecorationLayer(renderer.textureCache(),visuals);

        minimap = new Minimap(terrain, WORLD_SIZE, controls);
        minimap.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        worldTools=new WorldInteractionController(simulation,camera,controls);
        ui=new GameUi(simulation,worldTools,new InputMultiplexer(visuals,new SimulationControls(simulation),entityRenderer));
        ui.resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        worldTools.setBlocked((x,y)->ui.blocksPointer(x,y) || minimap.hitTest(x,y));
        Gdx.input.setInputProcessor(new InputMultiplexer(ui,minimap,controls,worldTools));
    }

    @Override
    public void render() {
        if(!ui.blocksCameraKeyboard())controls.update(Gdx.graphics.getDeltaTime());
        simulation.advance(Gdx.graphics.getDeltaTime());
        worldTools.updateFollow();
        ScreenUtils.clear(0.02f, 0.12f, 0.06f, 1f);
        var light=lighting.at(WorldClock.getInstance().dayFraction());
        renderer.render(camera,Gdx.graphics.getDeltaTime(),light);
        worldTools.renderWorld();
        entityRenderer.render(camera,Gdx.graphics.getDeltaTime(),decorations,light);
        weatherRenderer.render(camera,Gdx.graphics.getDeltaTime());
        minimap.render(camera);
        ui.render(Gdx.graphics.getDeltaTime(),seed,camera,chunks.loadedChunkCount(),renderer.visibleChunkCount());
        Gdx.graphics.setTitle("EcoSphere | FPS: " + Gdx.graphics.getFramesPerSecond());
    }

    @Override
    public void resize(int width, int height) {
        if (ui != null) { ui.resize(width,height); }
        if (controls != null) { controls.resize(width, height); }
        if (minimap != null && width > 0 && height > 0) { minimap.resize(width, height); }
    }

    @Override
    public void dispose() {
        Gdx.input.setInputProcessor(null);
        minimap.dispose();
        ui.dispose();
        worldTools.dispose();
        decorations.dispose();
        renderer.dispose();
        entityRenderer.dispose();
        weatherRenderer.dispose();
        chunks.clear();
    }
}
