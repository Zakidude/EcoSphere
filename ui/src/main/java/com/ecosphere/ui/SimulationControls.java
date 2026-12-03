package com.ecosphere.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.ecosphere.sim.Simulation;

/** Demonstrates encapsulation of simulation keyboard controls without changing camera input. */
public final class SimulationControls extends InputAdapter {
    private final Simulation simulation;
    public SimulationControls(Simulation simulation) { this.simulation = simulation; }
    @Override
    public boolean keyDown(int keycode) {
        switch (keycode) {
            case Input.Keys.L -> simulation.configureLod(!simulation.lodEnabled(),2048,2048,600);
            case Input.Keys.SPACE -> simulation.togglePause();
            case Input.Keys.LEFT_BRACKET -> simulation.setSpeed(Math.max(0.125, simulation.speed() / 2));
            case Input.Keys.RIGHT_BRACKET -> simulation.setSpeed(Math.min(64, simulation.speed() * 2));
            default -> { return false; }
        }
        return true;
    }
}
