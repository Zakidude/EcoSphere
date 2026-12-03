package com.ecosphere.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import java.util.Locale;
import com.ecosphere.sim.Simulation;

/** Demonstrates encapsulation of debug text, screen-space drawing, and UI resource ownership. */
public final class DebugOverlay implements Disposable {
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final Matrix4 projection = new Matrix4();
    private final Texture background;

    public DebugOverlay() {
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        try {
            pixel.setColor(1, 1, 1, 1);
            pixel.fill();
            background = new Texture(pixel);
        } finally {
            pixel.dispose();
        }
    }

    public void render(long seed, float x, float y, int loaded, int visible, int drawn, Simulation simulation) {
        int width = Gdx.graphics.getWidth();
        int height = Gdx.graphics.getHeight();
        projection.setToOrtho2D(0, 0, width, height);
        batch.setProjectionMatrix(projection);
        String text = String.format(Locale.ROOT,
                "Seed: %d%nCamera tile: %.1f, %.1f%nLoaded chunks: %d%nVisible chunks: %d (drawn: %d)%nWASD / Arrows: smooth pan | Wheel: zoom%nRight / Middle drag: pan | M: minimap",
                seed, x, y, loaded, visible, drawn);
        var counts = simulation.counts();
        text += String.format(Locale.ROOT, "%nSim: %.3fx%s | SPACE pause | [ / ] speed%n", simulation.speed(),
                simulation.isPaused() ? " (paused)" : "");
        for (var type : com.ecosphere.species.SpeciesType.values()) {
            text += type + ": " + counts.get(type) + "  ";
            if (type == com.ecosphere.species.SpeciesType.WOLF) { text += "\n"; }
        }
        text += String.format(Locale.ROOT, "%nEntities: %d | Average tick: %.3f ms",
                simulation.entities().size(), simulation.averageTickMillis());
        var population=simulation.populationTracker();
        text += String.format(Locale.ROOT,"%nBirths: %d | Deaths: age %d, hunger %d, eaten %d",
                population.births(),population.deaths().get(com.ecosphere.entity.DeathCause.OLD_AGE),
                population.deaths().get(com.ecosphere.entity.DeathCause.STARVATION),
                population.deaths().get(com.ecosphere.entity.DeathCause.EATEN));
        batch.begin();
        batch.setColor(0, 0, 0, 0.75f);
        batch.draw(background, 8, height - 228, 510, 220);
        batch.setColor(1, 1, 1, 1);
        font.draw(batch, text, 18, height - 18);
        batch.end();
    }

    @Override
    public void dispose() {
        font.dispose();
        background.dispose();
        batch.dispose();
    }
}
