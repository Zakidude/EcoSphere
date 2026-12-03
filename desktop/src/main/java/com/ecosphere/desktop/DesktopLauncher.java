package com.ecosphere.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

/**
 * Demonstrates encapsulation by keeping desktop startup configuration inside the launcher.
 */
public final class DesktopLauncher {
    private DesktopLauncher() {
    }

    /** Starts the desktop application. */
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("EcoSphere");
        configuration.setWindowedMode(1280, 720);
        configuration.setWindowSizeLimits(960,640,-1,-1);
        configuration.useVsync(true);
        configuration.setForegroundFPS(60);
        boolean demo=java.util.Arrays.asList(args).contains("--demo");
        new Lwjgl3Application(new EcoSphereApplication(42L,demo), configuration);
    }
}
