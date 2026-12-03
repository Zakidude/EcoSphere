package com.ecosphere.view;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.world.Biome;
import com.ecosphere.world.Chunk;
import com.ecosphere.world.ChunkManager;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Demonstrates encapsulation and the Observer pattern: owns GPU textures until their chunks leave the LRU.
 * Use and dispose on the libGDX render thread, like the associated ChunkManager.
 */
public final class ChunkTextureCache implements Disposable {
    private final ChunkManager chunks;
    private final Map<Chunk, Texture> textures = new HashMap<>();
    private final Consumer<Chunk> evictionListener = this::evict;

    public ChunkTextureCache(ChunkManager chunks) {
        this.chunks = chunks;
        chunks.addEvictionListener(evictionListener);
    }

    /** Uploads each resident chunk once, using one nearest-filtered pixel per tile. */
    public Texture textureFor(Chunk chunk) {
        return textures.computeIfAbsent(chunk, this::createTexture);
    }

    private Texture createTexture(Chunk chunk) {
        Pixmap pixels = new Pixmap(Chunk.size(), Chunk.size(), Pixmap.Format.RGBA8888);
        try {
            for (int x = 0; x < Chunk.size(); x++) {
                for (int y = 0; y < Chunk.size(); y++) {
                    Biome biome = chunk.tileAt(x, y).biome();
                    int rgba = (biome.red() << 24) | (biome.green() << 16) | (biome.blue() << 8) | 255;
                    // Pixmap rows run downward; world tile Y runs upward.
                    pixels.drawPixel(x, Chunk.size() - 1 - y, rgba);
                }
            }
            Texture texture = new Texture(pixels);
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return texture;
        } finally {
            pixels.dispose();
        }
    }

    private void evict(Chunk chunk) {
        Texture texture = textures.remove(chunk);
        if (texture != null) { texture.dispose(); }
    }

    @Override
    public void dispose() {
        chunks.removeEvictionListener(evictionListener);
        textures.values().forEach(Texture::dispose);
        textures.clear();
    }
}
