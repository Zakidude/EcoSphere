package com.ecosphere.view;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.ecosphere.gen.TerrainGenerator;
import java.util.ArrayList;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.world.Chunk;
import com.ecosphere.world.ChunkManager;

/** Demonstrates composition of chunk streaming, frustum culling, and cached texture drawing. */
public final class MapRenderer implements Disposable {
    private final VisualSettings settings;
    private final ShaderProgram shader;
    private float waterTime;
    private final ChunkManager chunks;
    private final ChunkTextureCache textures;
    private final SpriteBatch batch = new SpriteBatch();
    private final int worldSize;
    private int visibleChunkCount;
    private int drawnChunkCount;

    public MapRenderer(ChunkManager chunks,TerrainGenerator terrain,long seed,int worldSize,VisualSettings settings) {
        this.chunks = chunks;
        this.worldSize = worldSize;
        this.settings=settings;
        textures = new ChunkTextureCache(chunks,new TerrainPainter(terrain,seed,settings),settings);
        shader=new ShaderProgram(VERTEX,FRAGMENT);
        if(!shader.isCompiled())throw new IllegalStateException("Terrain shader: "+shader.getLog());
        batch.setShader(shader);
    }

    public void render(OrthographicCamera camera,float delta,DayNightLighting.Light light) {
        waterTime=(waterTime+delta)%10000;
        float halfWidth = camera.viewportWidth * camera.zoom / 2;
        float halfHeight = camera.viewportHeight * camera.zoom / 2;
        int minX = Math.clamp((int) Math.floor(camera.position.x - halfWidth), 0, worldSize);
        int minY = Math.clamp((int) Math.floor(camera.position.y - halfHeight), 0, worldSize);
        int maxX = Math.clamp((int) Math.ceil(camera.position.x + halfWidth), 0, worldSize);
        int maxY = Math.clamp((int) Math.ceil(camera.position.y + halfHeight), 0, worldSize);
        chunks.requestChunksInRect(minX, minY, maxX, maxY);
        chunks.generatePending(settings.newChunksPerFrame());
        visibleChunkCount = 0;
        drawnChunkCount = 0;
        var visible=new ArrayList<Chunk>();
        if(minX<maxX && minY<maxY) {
            for(int cy=Math.floorDiv(minY,Chunk.size());cy<=Math.floorDiv(maxY-1,Chunk.size());cy++) {
                for(int cx=Math.floorDiv(minX,Chunk.size());cx<=Math.floorDiv(maxX-1,Chunk.size());cx++) {
                    chunks.cachedChunk(cx,cy).ifPresent(visible::add);
                }
            }
        }
        textures.retainRequests(new java.util.HashSet<>(visible));
        for(var chunk:visible)textures.textureFor(chunk);
        textures.uploadReady(settings.uploadsPerFrame());
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        try {
            shader.setUniformf("u_time",waterTime*settings.shimmerSpeed());
            shader.setUniformf("u_shimmer",settings.shimmerStrength());shader.setUniformf("u_waveScale",settings.shimmerScale());
            shader.setUniformf("u_ambient",light.red(),light.green(),light.blue());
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
                        var region=textures.textureFor(chunk.get());
                        if(region.isPresent()) { batch.draw(region.get(),x,y,Chunk.size(),Chunk.size());drawnChunkCount++; }
                    }
                }
            }
        } finally {
            batch.end();
        }
    }

    public ChunkTextureCache textureCache() { return textures; }
    public int visibleChunkCount() { return visibleChunkCount; }
    public int drawnChunkCount() { return drawnChunkCount; }

    @Override
    public void dispose() {
        textures.dispose();
        batch.dispose();
        shader.dispose();
    }
    private static final String VERTEX="""
        attribute vec4 a_position;
        attribute vec4 a_color;
        attribute vec2 a_texCoord0;
        uniform mat4 u_projTrans;
        varying vec4 v_color;
        varying vec2 v_texCoords;
        varying vec2 v_world;
        void main() {
            v_color=a_color;v_color.a=v_color.a*(255.0/254.0);
            v_texCoords=a_texCoord0;v_world=a_position.xy;
            gl_Position=u_projTrans*a_position;
        }
        """;
    private static final String FRAGMENT="""
        #ifdef GL_ES
        precision mediump float;
        #endif
        varying vec4 v_color;
        varying vec2 v_texCoords;
        varying vec2 v_world;
        uniform sampler2D u_texture;
        uniform float u_time;
        uniform float u_shimmer;
        uniform float u_waveScale;
        uniform vec3 u_ambient;
        void main() {
            vec4 color=texture2D(u_texture,v_texCoords);
            float water=smoothstep(0.015,0.09,color.b-max(color.r,color.g*0.98));
            float wave=sin(v_world.x*u_waveScale+u_time)*cos(v_world.y*u_waveScale*0.83-u_time*0.6);
            color.rgb+=water*wave*u_shimmer;
            gl_FragColor=vec4(color.rgb*u_ambient,color.a)*v_color;
        }
        """;
}
