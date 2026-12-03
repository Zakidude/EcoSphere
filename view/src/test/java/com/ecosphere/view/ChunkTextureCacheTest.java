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
    private VisualSettings settings;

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
        settings=new VisualSettings();
        textures = new ChunkTextureCache(chunks,new TerrainPainter(terrain,42,settings),settings);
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

    private com.badlogic.gdx.graphics.g2d.TextureRegion ready(Chunk chunk) throws Exception {
        long deadline=System.nanoTime()+3_000_000_000L;
        do {
            var region=textures.textureFor(chunk);textures.uploadReady(2);region=textures.textureFor(chunk);
            if(region.isPresent())return region.get();Thread.sleep(1);
        } while(System.nanoTime()<deadline);
        throw new AssertionError("Raster not ready");
    }
    @Test
    void uploadsFourPixelsPerTileWithGuttersLinearFilteringAndWorldYOrientation() throws Exception {
        Chunk chunk=chunks.getChunk(0,0);
        assertTrue(textures.textureFor(chunk).isEmpty());assertEquals(0,generated);
        var region=ready(chunk);Texture texture=region.getTexture();
        assertSame(region,textures.textureFor(chunk).orElseThrow());assertEquals(1,generated);
        assertEquals(130,texture.getWidth());assertEquals(128,region.getRegionWidth());
        assertEquals(Texture.TextureFilter.Linear,texture.getMinFilter());
        byte[] pixels=uploads.getFirst();int width=130;
        int top=(1*width+65)*4,bottom=(128*width+65)*4;
        assertTrue(Byte.toUnsignedInt(pixels[top+1])>Byte.toUnsignedInt(pixels[top]));
        assertTrue(Byte.toUnsignedInt(pixels[bottom])>Byte.toUnsignedInt(pixels[bottom+1]));
        assertEquals(255,Byte.toUnsignedInt(pixels[top+3]));
    }
    @Test
    void evictionClearAndShutdownDeleteEachOwnedTextureExactlyOnce() throws Exception {
        Texture first = ready(chunks.getChunk(0, 0)).getTexture();
        int firstHandle = first.getTextureObjectHandle();
        Chunk secondChunk = chunks.getChunk(1, 0);
        assertEquals(List.of(firstHandle), deleted);
        assertEquals(0, first.getTextureObjectHandle());
        Texture second = ready(secondChunk).getTexture();
        int secondHandle = second.getTextureObjectHandle();
        chunks.clear();
        assertEquals(List.of(firstHandle, secondHandle), deleted);
        Texture third = ready(chunks.getChunk(0, 0)).getTexture();
        int thirdHandle = third.getTextureObjectHandle();
        textures.dispose();
        assertEquals(List.of(firstHandle, secondHandle, thirdHandle), deleted);
        chunks.clear(); // Listener was detached; no duplicate deletion on shutdown.
        textures.dispose();
        assertEquals(3, deleted.size());
    }
    @Test
    void qualityReplacementKeepsOldTextureAndHonorsUploadBudget() throws Exception {
        var chunk=chunks.getChunk(0,0);Texture old=ready(chunk).getTexture();
        settings.keyDown(com.badlogic.gdx.Input.Keys.F3);
        assertSame(old,textures.textureFor(chunk).orElseThrow().getTexture());
        assertEquals(0,textures.uploadReady(0));
        long deadline=System.nanoTime()+3_000_000_000L;
        while(textures.textureFor(chunk).orElseThrow().getTexture()==old && System.nanoTime()<deadline) { textures.uploadReady(1);Thread.sleep(1); }
        assertNotSame(old,textures.textureFor(chunk).orElseThrow().getTexture());
        assertEquals(66,textures.textureFor(chunk).orElseThrow().getTexture().getWidth());
        assertEquals(0,old.getTextureObjectHandle());
    }
}
