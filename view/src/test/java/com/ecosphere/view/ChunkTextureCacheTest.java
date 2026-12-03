package com.ecosphere.view;

import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.world.Biome;
import com.ecosphere.world.Chunk;
import com.ecosphere.world.ChunkManager;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Demonstrates Observer resource ownership using recorded GL uploads and deletions without a display. */
class ChunkTextureCacheTest {
    private final List<Integer> deleted = new ArrayList<>();
    private final List<byte[]> uploads = new ArrayList<>();
    private int generated;
    private GL20 previousGl;
    private GL20 previousGl20;
    private Graphics previousGraphics;
    private ChunkManager chunks;
    private ChunkTextureCache textures;

    @BeforeEach
    void recordTextureOperations() {
        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGl20 = Gdx.gl20;
        previousGraphics = Gdx.graphics;
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(),
                new Class<?>[] {Graphics.class}, (proxy, method, args) -> {
                    if (method.getName().equals("supportsExtension")) { return false; }
                    throw new UnsupportedOperationException(method.getName());
                });
        Gdx.gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] {GL20.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("glGenTexture")) { return ++generated; }
                    if (method.getName().equals("glDeleteTexture")) { deleted.add((int) args[0]); }
                    if (method.getName().equals("glTexImage2D")) {
                        ByteBuffer pixels = ((ByteBuffer) args[8]).duplicate();
                        byte[] data = new byte[pixels.remaining()];
                        pixels.get(data);
                        uploads.add(data);
                    }
                    if (method.getReturnType() == void.class) { return null; }
                    throw new UnsupportedOperationException(method.getName());
                });
        Gdx.gl20 = Gdx.gl;
        TerrainGenerator terrain = new TerrainGenerator((x, y) -> 0, (x, y) -> y / 16.0 - 1,
                (x, y) -> 0, (height, moisture, temperature) -> moisture < 0.5 ? Biome.DESERT : Biome.FOREST);
        chunks = new ChunkManager(terrain, 1);
        textures = new ChunkTextureCache(chunks);
    }

    @AfterEach
    void releaseResourcesAndRestoreGl() {
        try {
            textures.dispose();
        } finally {
            Gdx.gl = previousGl;
            Gdx.gl20 = previousGl20;
            Gdx.graphics = previousGraphics;
        }
    }

    @Test
    void uploadsBiomePixelsOnceWithNearestFilteringAndWorldYOrientation() {
        Chunk chunk = chunks.getChunk(0, 0);
        Texture texture = textures.textureFor(chunk);
        assertSame(texture, textures.textureFor(chunk));
        assertEquals(1, generated);
        assertEquals(1, uploads.size());
        assertEquals(32, texture.getWidth());
        assertEquals(32, texture.getHeight());
        assertEquals(Texture.TextureFilter.Nearest, texture.getMinFilter());
        assertEquals(Texture.TextureFilter.Nearest, texture.getMagFilter());
        byte[] pixels = uploads.getFirst();
        assertEquals(32 * 32 * 4, pixels.length);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                Biome biome = chunk.tileAt(x, y).biome();
                int offset = ((31 - y) * 32 + x) * 4;
                assertEquals(biome.red(), Byte.toUnsignedInt(pixels[offset]));
                assertEquals(biome.green(), Byte.toUnsignedInt(pixels[offset + 1]));
                assertEquals(biome.blue(), Byte.toUnsignedInt(pixels[offset + 2]));
                assertEquals(255, Byte.toUnsignedInt(pixels[offset + 3]));
            }
        }
    }

    @Test
    void evictionClearAndShutdownDeleteEachOwnedTextureExactlyOnce() {
        Texture first = textures.textureFor(chunks.getChunk(0, 0));
        int firstHandle = first.getTextureObjectHandle();
        Chunk secondChunk = chunks.getChunk(1, 0);
        assertEquals(List.of(firstHandle), deleted);
        assertEquals(0, first.getTextureObjectHandle());
        Texture second = textures.textureFor(secondChunk);
        int secondHandle = second.getTextureObjectHandle();
        chunks.clear();
        assertEquals(List.of(firstHandle, secondHandle), deleted);
        Texture third = textures.textureFor(chunks.getChunk(0, 0));
        int thirdHandle = third.getTextureObjectHandle();
        textures.dispose();
        assertEquals(List.of(firstHandle, secondHandle, thirdHandle), deleted);
        chunks.clear(); // Listener was detached; no duplicate deletion on shutdown.
        textures.dispose();
        assertEquals(3, deleted.size());
    }
}
