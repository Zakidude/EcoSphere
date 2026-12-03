package com.ecosphere.view;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.ecosphere.world.Chunk;

/** Demonstrates inheritance and encapsulation of inertial pan, anchored zoom, dragging, and world bounds. */
public final class CameraController extends InputAdapter {
    private static final float VIEW_HEIGHT = 180f;
    private static final float MIN_ZOOM = 0.25f;
    private static final float MAX_ZOOM = 2f;
    private static final float SCROLL_FACTOR = 1.15f;
    private final OrthographicCamera camera;
    private final int worldSize;
    private final int chunkCapacity;
    private final CameraSettings settings;
    private float velocityX;
    private float velocityY;
    private float targetZoom = 1;
    private float anchorX;
    private float anchorY;
    private int screenWidth;
    private int screenHeight;
    private int dragPointer = -1;
    private int dragButton;
    private int dragX;
    private int dragY;

    public CameraController(OrthographicCamera camera, int worldSize, int chunkCapacity) {
        this(camera, worldSize, chunkCapacity, new CameraSettings());
    }

    public CameraController(OrthographicCamera camera, int worldSize, int chunkCapacity, CameraSettings settings) {
        if (worldSize < 1 || chunkCapacity < 9) {
            throw new IllegalArgumentException("World must be positive and cache must hold at least 9 chunks");
        }
        this.camera = camera;
        this.worldSize = worldSize;
        this.chunkCapacity = chunkCapacity;
        this.settings = java.util.Objects.requireNonNull(settings, "settings");
        camera.position.set(worldSize / 2f, worldSize / 2f, 0);
    }

    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) { return; }
        screenWidth = width;
        screenHeight = height;
        camera.viewportHeight = VIEW_HEIGHT;
        camera.viewportWidth = VIEW_HEIGHT * width / height;
        clampAndUpdate();
    }

    public void update(float deltaSeconds) {
        if (!Float.isFinite(deltaSeconds) || deltaSeconds < 0) {
            throw new IllegalArgumentException("Delta time must be finite and nonnegative");
        }
        float x = 0;
        float y = 0;
        if (pressed(Input.Keys.A, Input.Keys.LEFT)) { x--; }
        if (pressed(Input.Keys.D, Input.Keys.RIGHT)) { x++; }
        if (pressed(Input.Keys.S, Input.Keys.DOWN)) { y--; }
        if (pressed(Input.Keys.W, Input.Keys.UP)) { y++; }
        if (x != 0 && y != 0) { x /= (float) Math.sqrt(2); y /= (float) Math.sqrt(2); }
        if (dragPointer >= 0) { x = 0; y = 0; }
        // Exact integration of dv/dt = acceleration * input * zoom - damping * velocity.
        double decay = Math.exp(-settings.damping() * deltaSeconds);
        double integral = (1 - decay) / settings.damping();
        float steadyX = settings.acceleration() * camera.zoom * x / settings.damping();
        float steadyY = settings.acceleration() * camera.zoom * y / settings.damping();
        camera.position.add((float) (steadyX * deltaSeconds + (velocityX - steadyX) * integral),
                (float) (steadyY * deltaSeconds + (velocityY - steadyY) * integral), 0);
        velocityX = (float) (steadyX + (velocityX - steadyX) * decay);
        velocityY = (float) (steadyY + (velocityY - steadyY) * decay);
        float oldZoom = camera.zoom;
        camera.zoom = (float) (targetZoom + (camera.zoom - targetZoom)
                * Math.exp(-settings.zoomSpeed() * deltaSeconds));
        camera.position.add(anchorX * camera.viewportWidth * (oldZoom - camera.zoom),
                anchorY * camera.viewportHeight * (oldZoom - camera.zoom), 0);
        clampAndUpdate();
    }

    private boolean pressed(int first, int second) {
        return Gdx.input.isKeyPressed(first) || Gdx.input.isKeyPressed(second);
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        anchorX = (float) Gdx.input.getX() / screenWidth - 0.5f;
        anchorY = 0.5f - (float) Gdx.input.getY() / screenHeight;
        targetZoom *= (float) Math.pow(SCROLL_FACTOR, amountY);
        targetZoom = Math.clamp(targetZoom, Math.min(MIN_ZOOM, maximumZoom()), maximumZoom());
        return true;
    }

    /** Repositions immediately for minimap navigation and clears residual motion. */
    public void moveTo(float x, float y) {
        camera.position.set(x, y, 0);
        velocityX = 0;
        velocityY = 0;
        targetZoom = camera.zoom;
        clampAndUpdate();
    }

    /** Tracks a selected entity while preserving the pending smooth zoom target. */
    public void follow(float x, float y) {
        camera.position.set(x, y, 0);
        velocityX = 0;
        velocityY = 0;
        clampAndUpdate();
    }

    @Override
    public boolean touchDown(int x, int y, int pointer, int button) {
        if (dragPointer >= 0 || (button != Input.Buttons.MIDDLE && button != Input.Buttons.RIGHT)) { return false; }
        dragPointer = pointer;
        dragButton = button;
        dragX = x;
        dragY = y;
        velocityX = 0;
        velocityY = 0;
        targetZoom = camera.zoom;
        return true;
    }

    @Override
    public boolean touchDragged(int x, int y, int pointer) {
        if (pointer != dragPointer) { return false; }
        camera.position.add((dragX - x) * camera.viewportWidth * camera.zoom / screenWidth,
                (y - dragY) * camera.viewportHeight * camera.zoom / screenHeight, 0);
        dragX = x;
        dragY = y;
        clampAndUpdate();
        return true;
    }

    @Override
    public boolean touchUp(int x, int y, int pointer, int button) {
        if (pointer != dragPointer || button != dragButton) { return false; }
        dragPointer = -1;
        return true;
    }

    @Override
    public boolean touchCancelled(int x, int y, int pointer, int button) {
        return touchUp(x, y, pointer, button);
    }

    private float maximumZoom() {
        // Allow for one extra chunk at each axis boundary. Even unusual window aspect
        // ratios cannot request more visible chunks than the LRU can retain.
        float cacheSpan = ((int) Math.sqrt(chunkCapacity) - 1) * Chunk.size();
        float maxZoom = Math.min(MAX_ZOOM, cacheSpan / Math.max(camera.viewportWidth, camera.viewportHeight));
        maxZoom = Math.min(maxZoom, worldSize / Math.max(camera.viewportWidth, camera.viewportHeight));
        return maxZoom;
    }

    private void clampAndUpdate() {
        float maxZoom = maximumZoom();
        camera.zoom = Math.clamp(camera.zoom, Math.min(MIN_ZOOM, maxZoom), maxZoom);
        targetZoom = Math.clamp(targetZoom, Math.min(MIN_ZOOM, maxZoom), maxZoom);
        float halfWidth = camera.viewportWidth * camera.zoom / 2;
        float halfHeight = camera.viewportHeight * camera.zoom / 2;
        float x = Math.clamp(camera.position.x, halfWidth, worldSize - halfWidth);
        float y = Math.clamp(camera.position.y, halfHeight, worldSize - halfHeight);
        if (x != camera.position.x) { velocityX = 0; }
        if (y != camera.position.y) { velocityY = 0; }
        camera.position.set(x, y, 0);
        camera.update();
    }
}
