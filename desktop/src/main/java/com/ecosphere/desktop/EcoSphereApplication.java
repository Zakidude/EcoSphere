package com.ecosphere.desktop;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.ui.DebugOverlay;
import com.ecosphere.ui.SimulationControls;
import com.ecosphere.sim.Simulation;
import com.ecosphere.view.AnimatedEntityRenderer;
import java.util.Random;
import com.ecosphere.view.CameraController;
import com.ecosphere.view.MapRenderer;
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
    private DebugOverlay overlay;
    private Minimap minimap;
    private Simulation simulation;
    private AnimatedEntityRenderer entityRenderer;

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
        controls = new CameraController(camera, WORLD_SIZE, chunks.maxChunks());
        controls.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        renderer = new MapRenderer(chunks, WORLD_SIZE);
        overlay = new DebugOverlay();
        minimap = new Minimap(terrain, WORLD_SIZE, controls);
        minimap.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        Gdx.input.setInputProcessor(new InputMultiplexer(minimap, new SimulationControls(simulation), entityRenderer, controls));
    }

    @Override
    public void render() {
        controls.update(Gdx.graphics.getDeltaTime());
        simulation.advance(Gdx.graphics.getDeltaTime());
        ScreenUtils.clear(0.02f, 0.12f, 0.06f, 1f);
        renderer.render(camera);
        entityRenderer.render(camera, Gdx.graphics.getDeltaTime());
        minimap.render(camera);
        overlay.render(seed, camera.position.x, camera.position.y, chunks.loadedChunkCount(),
                renderer.visibleChunkCount(), renderer.drawnChunkCount(), simulation);
        Gdx.graphics.setTitle("EcoSphere | FPS: " + Gdx.graphics.getFramesPerSecond());
    }

    @Override
    public void resize(int width, int height) {
        if (controls != null) { controls.resize(width, height); }
        if (minimap != null && width > 0 && height > 0) { minimap.resize(width, height); }
    }

    @Override
    public void dispose() {
        Gdx.input.setInputProcessor(null);
        minimap.dispose();
        overlay.dispose();
        renderer.dispose();
        entityRenderer.dispose();
        chunks.clear();
    }
}
