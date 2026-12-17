package com.ecosphere.view;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.world.Biome;
import com.ecosphere.world.MinimapProjection;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Demonstrates encapsulation of background sampling, render-thread GPU ownership, and captured minimap input. */
public final class Minimap extends InputAdapter implements Disposable {
    private static final int SAMPLE_STEP = 16;
    private static final int DISPLAY_SIZE = 200;
    private static final int MARGIN = 16;
    private final CameraController controls;
    private final MinimapProjection projection;
    private final int resolution;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "ecosphere-minimap");
        thread.setDaemon(true);
        return thread;
    });
    private final CompletableFuture<int[]> pixels;
    private SpriteBatch batch;
    private BitmapFont font;
    private Texture white;
    private Texture texture;
    private final MinimapPopulationModel population=new MinimapPopulationModel();
    private boolean showPopulation;
    private boolean visible = true;
    public void setPopulation(java.util.List<com.ecosphere.sim.SaveData.EntityData> snapshot) { population.update(snapshot); }
    public boolean populationVisible() { return showPopulation; }
    private boolean failed;
    private boolean disposed;
    private int capturedPointer = -1;
    private int capturedButton;
    private int screenHeight;
    private int left;
    private int side;

    public Minimap(TerrainGenerator generator, int worldSize, CameraController controls) {
        this.controls = controls;
        projection = new MinimapProjection(worldSize);
        resolution = (worldSize + SAMPLE_STEP - 1) / SAMPLE_STEP;
        pixels = CompletableFuture.supplyAsync(() -> {
            int[] data = new int[resolution * resolution];
            for (int y = 0; y < resolution; y++) {
                if (Thread.currentThread().isInterrupted()) { throw new java.util.concurrent.CancellationException(); }
                for (int x = 0; x < resolution; x++) {
                    Biome biome = generator.tileAt(x * SAMPLE_STEP, y * SAMPLE_STEP).biome();
                    data[(resolution - 1 - y) * resolution + x] =
                            (biome.red() << 24) | (biome.green() << 16) | (biome.blue() << 8) | 255;
                }
            }
            return data;
        }, worker);
        worker.shutdown();
    }

    public void resize(int width, int height) {
        screenHeight = height;
        side = Math.max(1, Math.min(DISPLAY_SIZE, Math.min(width, height) - 2 * MARGIN));
        left = Math.max(0, width - MARGIN - side);
    }

    public void render(OrthographicCamera camera) {
        if (!visible || disposed) { return; }
        if (batch == null) {
            batch = new SpriteBatch();
            font = new BitmapFont();
            Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            try {
                pixel.setColor(1, 1, 1, 1);
                pixel.fill();
                white = new Texture(pixel);
            } finally { pixel.dispose(); }
        }
        if (texture == null && !failed && pixels.isDone()) {
            try {
                int[] data = pixels.join();
                Pixmap map = new Pixmap(resolution, resolution, Pixmap.Format.RGBA8888);
                try {
                    for (int y = 0; y < resolution; y++) {
                        for (int x = 0; x < resolution; x++) { map.drawPixel(x, y, data[y * resolution + x]); }
                    }
                    texture = new Texture(map);
                    texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                } finally { map.dispose(); }
            } catch (java.util.concurrent.CompletionException | java.util.concurrent.CancellationException error) {
                failed = true;
            }
        }
        batch.setProjectionMatrix(new Matrix4().setToOrtho2D(0, 0, Gdx.graphics.getWidth(), screenHeight));
        batch.begin();
        batch.setColor(0.9f, 0.9f, 0.9f, 1);
        batch.draw(white, left - 2, MARGIN - 2, side + 4, side + 4);
        batch.setColor(0.04f, 0.08f, 0.06f, 1);
        batch.draw(white, left, MARGIN, side, side);
        batch.setColor(1, 1, 1, 1);
        if (texture == null) {
            font.draw(batch, failed ? "Unavailable" : "Generating...", left + 20, MARGIN + side / 2f);
        } else {
            batch.draw(texture, left, MARGIN, side, side);
        }
        if(showPopulation)for(var dot:population.dots()) {
            float dx=left+(float)dot.x()*(side-2),dy=MARGIN+(float)dot.y()*(side-2);
            int rgb=dot.group().color();boolean plant=dot.group()==MinimapPopulationModel.Group.PLANTS;
            float diameter=plant?1:dot.group()==MinimapPopulationModel.Group.PREDATORS?2:1.5f;
            if(!plant){batch.setColor(0,0,0,.5f);batch.draw(white,dx-.5f,dy-.5f,diameter+1,diameter+1);}
            batch.setColor((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f,plant?.65f:1);batch.draw(white,dx,dy,diameter,diameter);
        }
        if(showPopulation){font.setColor(.45f,.93f,.74f,1);font.draw(batch,"Herb",left,MARGIN+side+14);font.setColor(1,.44f,.37f,1);font.draw(batch,"Pred",left+48,MARGIN+side+14);font.setColor(.94f,.84f,.49f,1);font.draw(batch,"Plant",left+96,MARGIN+side+14);font.setColor(1,1,1,1);}
        float x0 = left + (float) projection.toPixel(camera.position.x - camera.viewportWidth * camera.zoom / 2, side);
        float y0 = MARGIN + (float) projection.toPixel(camera.position.y - camera.viewportHeight * camera.zoom / 2, side);
        float x1 = left + (float) projection.toPixel(camera.position.x + camera.viewportWidth * camera.zoom / 2, side);
        float y1 = MARGIN + (float) projection.toPixel(camera.position.y + camera.viewportHeight * camera.zoom / 2, side);
        batch.setColor(0, 0, 0, 1);
        outline(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 3);
        batch.setColor(1, 1, 1, 1);
        outline(x0, y0, x1, y1, 1);
        batch.end();
    }

    private void outline(float x0, float y0, float x1, float y1, float thickness) {
        batch.draw(white, x0, y0, x1 - x0, thickness);
        batch.draw(white, x0, y1 - thickness, x1 - x0, thickness);
        batch.draw(white, x0, y0, thickness, y1 - y0);
        batch.draw(white, x1 - thickness, y0, thickness, y1 - y0);
    }

    private boolean contains(int x, int y) {
        int upY = screenHeight - y;
        return visible && x >= left - 2 && x <= left + side + 2
                && upY >= MARGIN - 2 && upY <= MARGIN + side + 2;
    }

    /** Read-only screen-space hit test for UI cursor previews. */
    public boolean hitTest(int x, int y) { return contains(x, y); }

    private void navigate(int x, int y) {
        controls.moveTo((float) projection.toTile(x - left, side),
                (float) projection.toTile(screenHeight - y - MARGIN, side));
    }

    @Override
    public boolean touchDown(int x, int y, int pointer, int button) {
        if (capturedPointer >= 0 || !contains(x, y)) { return false; }
        capturedPointer = pointer;
        capturedButton = button;
        navigate(x, y);
        return true;
    }

    @Override
    public boolean touchDragged(int x, int y, int pointer) {
        if (pointer != capturedPointer) { return false; }
        if (visible) { navigate(x, y); }
        return true;
    }

    @Override
    public boolean touchUp(int x, int y, int pointer, int button) {
        if (pointer != capturedPointer || button != capturedButton) { return false; }
        capturedPointer = -1;
        return true;
    }

    @Override
    public boolean touchCancelled(int x, int y, int pointer, int button) {
        return touchUp(x, y, pointer, button);
    }

    @Override
    public boolean keyDown(int keycode) {
        if(keycode==Input.Keys.B){showPopulation=!showPopulation;return true;}
        if (keycode != Input.Keys.M) { return false; }
        visible = !visible;
        return true;
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        return contains(Gdx.input.getX(), Gdx.input.getY());
    }

    @Override
    public void dispose() {
        disposed = true;
        pixels.cancel(true);
        worker.shutdownNow();
        if (texture != null) { texture.dispose(); }
        if (white != null) { white.dispose(); }
        if (font != null) { font.dispose(); }
        if (batch != null) { batch.dispose(); }
    }
}
