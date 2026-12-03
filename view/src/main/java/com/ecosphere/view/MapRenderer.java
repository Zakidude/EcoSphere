package com.ecosphere.view;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.world.Chunk;
import com.ecosphere.world.ChunkManager;

/** Demonstrates composition of chunk streaming, frustum culling, and cached texture drawing. */
public final class MapRenderer implements Disposable {
    private static final int NEW_CHUNKS_PER_FRAME = 2;
    private final ChunkManager chunks;
    private final ChunkTextureCache textures;
    private final SpriteBatch batch = new SpriteBatch();
    private final int worldSize;
    private int visibleChunkCount;
    private int drawnChunkCount;

    public MapRenderer(ChunkManager chunks, int worldSize) {
        this.chunks = chunks;
        this.worldSize = worldSize;
        textures = new ChunkTextureCache(chunks);
    }

    public void render(OrthographicCamera camera) {
        float halfWidth = camera.viewportWidth * camera.zoom / 2;
        float halfHeight = camera.viewportHeight * camera.zoom / 2;
        int minX = Math.clamp((int) Math.floor(camera.position.x - halfWidth), 0, worldSize);
        int minY = Math.clamp((int) Math.floor(camera.position.y - halfHeight), 0, worldSize);
        int maxX = Math.clamp((int) Math.ceil(camera.position.x + halfWidth), 0, worldSize);
        int maxY = Math.clamp((int) Math.ceil(camera.position.y + halfHeight), 0, worldSize);
        chunks.requestChunksInRect(minX, minY, maxX, maxY);
        chunks.generatePending(NEW_CHUNKS_PER_FRAME);
        visibleChunkCount = 0;
        drawnChunkCount = 0;
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        try {
            if (minX >= maxX || minY >= maxY) { return; }
            for (int cy = Math.floorDiv(minY, Chunk.size()); cy <= Math.floorDiv(maxY - 1, Chunk.size()); cy++) {
                for (int cx = Math.floorDiv(minX, Chunk.size()); cx <= Math.floorDiv(maxX - 1, Chunk.size()); cx++) {
                    float x = cx * Chunk.size();
                    float y = cy * Chunk.size();
                    if (!camera.frustum.boundsInFrustum(x + Chunk.size() / 2f, y + Chunk.size() / 2f,
                            0, Chunk.size() / 2f, Chunk.size() / 2f, 0)) { continue; }
                    visibleChunkCount++;
                    var chunk = chunks.cachedChunk(cx, cy);
                    if (chunk.isPresent()) {
                        batch.draw(textures.textureFor(chunk.get()), x, y, Chunk.size(), Chunk.size());
                        drawnChunkCount++;
                    }
                }
            }
        } finally {
            batch.end();
        }
    }

    public int visibleChunkCount() { return visibleChunkCount; }
    public int drawnChunkCount() { return drawnChunkCount; }

    @Override
    public void dispose() {
        textures.dispose();
        batch.dispose();
    }
}
