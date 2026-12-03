package com.ecosphere.ui;
import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.Input;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.sim.Simulation;
import com.ecosphere.world.ChunkManager;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Demonstrates encapsulation by checking simulation key routing and bounded speed changes. */
class SimulationControlsTest {
    @Test
    void keysAdjustSpeedPauseAndLeaveCameraKeysUnconsumed() {
        TerrainGenerator terrain = new TerrainGenerator(42);
        Simulation sim = new Simulation(terrain, new ChunkManager(terrain), new Random(42));
        SimulationControls controls = new SimulationControls(sim);
        assertTrue(controls.keyDown(Input.Keys.RIGHT_BRACKET));
        assertEquals(2, sim.speed());
        assertTrue(controls.keyDown(Input.Keys.LEFT_BRACKET));
        assertEquals(1, sim.speed());
        for (int i = 0; i < 20; i++) { controls.keyDown(Input.Keys.LEFT_BRACKET); }
        assertEquals(0.125, sim.speed());
        for (int i = 0; i < 20; i++) { controls.keyDown(Input.Keys.RIGHT_BRACKET); }
        assertEquals(64, sim.speed());
        controls.keyDown(Input.Keys.SPACE);
        assertTrue(sim.isPaused());
        controls.keyDown(Input.Keys.SPACE);
        assertFalse(sim.isPaused());
        assertFalse(controls.keyDown(Input.Keys.W));
    }
}
