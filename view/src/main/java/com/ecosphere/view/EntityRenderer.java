package com.ecosphere.view;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.entity.LivingThing;
import java.util.List;

/** Demonstrates polymorphism by drawing all species through LivingThing appearance accessors. */
public final class EntityRenderer implements Disposable {
    private final ShapeRenderer shapes = new ShapeRenderer();

    public void render(OrthographicCamera camera, List<LivingThing> entities, double alpha) {
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (LivingThing entity : entities) {
            float x = (float) entity.interpolatedX(alpha);
            float y = (float) entity.interpolatedY(alpha);
            float size = (float) entity.size();
            if (!entity.isAlive() || !camera.frustum.boundsInFrustum(x, y, 0, size / 2, size / 2, 0)) { continue; }
            int color = entity.color();
            shapes.setColor(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, 1);
            shapes.rect(x - size / 2, y - size / 2, size, size);
        }
        shapes.end();
    }

    @Override
    public void dispose() { shapes.dispose(); }
}
