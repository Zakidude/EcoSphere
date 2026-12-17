package com.ecosphere.view;

import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.ecosphere.gen.TerrainGenerator;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.*;

/** Demonstrates encapsulation by testing smooth input, projection anchoring, and captured gestures. */
class CameraControllerTest {
    private final Set<Integer> pressed = new HashSet<>();
    private OrthographicCamera camera;
    private CameraController controls;
    private Input previous;

    @BeforeEach
    void setup() {
        GdxNativesLoader.load();
        previous = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isKeyPressed" -> pressed.contains((int) args[0]);
                    case "getX" -> 1000;
                    case "getY" -> 180;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        camera = new OrthographicCamera();
        controls = new CameraController(camera, 4096, 512);
        controls.resize(1280, 720);
    }

    @AfterEach
    void restore() { Gdx.input = previous; }

    @Test
    void defaultViewRestoresTheOriginalThreeHundredTwentyByOneHundredEightyTiles() {
        assertEquals(180,camera.viewportHeight);
        assertEquals(320,camera.viewportWidth,.001);
        assertEquals(1,camera.zoom);
    }

    @Test
    void panAcceleratesAndDampsAtEquivalentFrameRates() {
        pressed.add(Input.Keys.D);
        controls.update(1f);
        float oneStep = camera.position.x;
        assertTrue(oneStep > 2150 && oneStep < 2168);
        setupCamera();
        for (int i = 0; i < 120; i++) { controls.update(1f / 120); }
        assertEquals(oneStep, camera.position.x, 0.01);
        pressed.clear();
        float before = camera.position.x;
        controls.update(0.1f);
        assertTrue(camera.position.x > before); // Momentum persists briefly after release.
        controls.update(2f);
        before = camera.position.x;
        controls.update(0.1f);
        assertEquals(before, camera.position.x, 0.001);
    }

    private void setupCamera() {
        camera = new OrthographicCamera();
        controls = new CameraController(camera, 4096, 512);
        controls.resize(1280, 720);
    }

    @Test
    void diagonalIsNormalizedAndSpeedScalesWithZoom() {
        pressed.add(Input.Keys.D);
        controls.update(0.5f);
        double straight = camera.position.x - 2048;
        setupCamera();
        pressed.add(Input.Keys.W);
        controls.update(0.5f);
        assertEquals(straight, Math.hypot(camera.position.x - 2048, camera.position.y - 2048), 0.001);
        pressed.remove(Input.Keys.W);
        setupCamera();
        camera.zoom = 2;
        controls.moveTo(2048, 2048); // Also synchronizes the zoom target.
        controls.update(0.5f);
        assertEquals(straight * 2, camera.position.x - 2048, 0.001);
    }

    @Test
    void zoomEasesWithoutMovingWorldPointUnderCursor() {
        float nx = 1000f / 1280 - 0.5f;
        float ny = 0.5f - 180f / 720;
        float worldX = camera.position.x + nx * camera.viewportWidth * camera.zoom;
        float worldY = camera.position.y + ny * camera.viewportHeight * camera.zoom;
        controls.scrolled(0, -100);
        assertEquals(1, camera.zoom);
        controls.update(0.05f);
        assertTrue(camera.zoom > 0.25 && camera.zoom < 1);
        assertEquals(worldX, camera.position.x + nx * camera.viewportWidth * camera.zoom, 0.001);
        assertEquals(worldY, camera.position.y + ny * camera.viewportHeight * camera.zoom, 0.001);
        controls.update(3);
        assertEquals(0.25f, camera.zoom, 0.00001);
        controls.scrolled(0, 100);
        controls.update(3);
        assertEquals(2, camera.zoom, 0.00001);
    }

    @Test
    void rightAndMiddleDragUseWorldScaleAndRequireMatchingPointer() {
        for (int button : new int[] {Input.Buttons.RIGHT, Input.Buttons.MIDDLE}) {
            controls.moveTo(2048, 2048);
            assertTrue(controls.touchDown(500, 300, 0, button));
            assertFalse(controls.touchDragged(550, 340, 1));
            assertTrue(controls.touchDragged(540, 340, 0));
            assertEquals(2048 - 40 * camera.viewportWidth / 1280, camera.position.x, 0.001);
            assertEquals(2048 + 40 * camera.viewportHeight / 720, camera.position.y, 0.001);
            assertTrue(controls.touchUp(540, 340, 0, button));
            assertFalse(controls.touchDragged(600, 400, 0));
        }
        assertFalse(controls.touchDown(0, 0, 0, Input.Buttons.LEFT));
    }

    @Test
    void minimapCapturesGestureEvenOutsideItsBoundsAndToggleRestoresWorldInput() {
        Minimap minimap = new Minimap(new TerrainGenerator(42), 4096, controls);
        try {
            minimap.resize(1280, 720);
            InputMultiplexer input = new InputMultiplexer(minimap, controls);
            assertTrue(input.touchDown(1164, 604, 0, Input.Buttons.RIGHT)); // Minimap center.
            assertEquals(2048, camera.position.x, 0.001);
            assertTrue(input.touchDragged(900, 600, 0));
            assertEquals(camera.viewportWidth / 2, camera.position.x, 0.001); // Minimap clamps to west edge.
            assertTrue(input.touchUp(900, 600, 0, Input.Buttons.RIGHT));
            controls.moveTo(2048, 2048);
            input.keyDown(Input.Keys.M);
            assertTrue(input.touchDown(1164, 604, 0, Input.Buttons.RIGHT)); // Hidden: world drag.
            input.touchDragged(1204, 604, 0);
            assertEquals(2048 - 40 * camera.viewportWidth / 1280, camera.position.x, 0.001);
            input.touchUp(1204, 604, 0, Input.Buttons.RIGHT);
        } finally { minimap.dispose(); }
    }

    @Test
    void clampsViewportAndCacheWorkingSetAfterResizeAndMotion() {
        for (int[] size : new int[][] {{1280,720}, {720,1280}, {8000,200}, {200,8000}}) {
            controls.resize(size[0], size[1]);
            controls.scrolled(0, 100);
            controls.update(3);
            int columns = (int) Math.ceil(camera.viewportWidth * camera.zoom / 32) + 1;
            int rows = (int) Math.ceil(camera.viewportHeight * camera.zoom / 32) + 1;
            assertTrue(columns * rows <= 512);
            for (int edge : new int[] {-10000, 10000}) {
                controls.moveTo(edge, edge);
                assertTrue(camera.position.x - camera.viewportWidth * camera.zoom / 2 >= 0);
                assertTrue(camera.position.y - camera.viewportHeight * camera.zoom / 2 >= 0);
                assertTrue(camera.position.x + camera.viewportWidth * camera.zoom / 2 <= 4096);
                assertTrue(camera.position.y + camera.viewportHeight * camera.zoom / 2 <= 4096);
            }
        }
    }

    @Test
    void settingsAndDeltaAreValidated() {
        CameraSettings defaults = new CameraSettings();
        assertEquals(1440, defaults.acceleration());
        assertEquals(12, defaults.damping());
        assertEquals(12, defaults.zoomSpeed());
        assertThrows(IllegalArgumentException.class, () -> new CameraSettings(0, 12, 12));
        assertThrows(IllegalArgumentException.class, () -> new CameraSettings(1, Float.NaN, 1));
        assertThrows(IllegalArgumentException.class, () -> new CameraSettings(1, 1, -1));
        assertThrows(IllegalArgumentException.class, () -> controls.update(Float.NaN));
    }
    @Test
    void followPreservesSmoothZoomTargetAndClampsToWorld() {
        controls.scrolled(0,-2);controls.update(.02f);float before=camera.zoom;
        controls.follow(3000,3000);controls.update(.1f);
        assertTrue(camera.zoom<before);
        controls.follow(-100,-100);
        assertTrue(camera.position.x-camera.viewportWidth*camera.zoom/2>=0);
        assertTrue(camera.position.y-camera.viewportHeight*camera.zoom/2>=0);
    }
}
