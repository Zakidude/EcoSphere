package com.ecosphere.view;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.world.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
/** Demonstrates Observer ownership and worker/render-thread separation for bounded terrain texture generation. */
public final class ChunkTextureCache implements Disposable {
    /** Encapsulates one resident chunk's old texture and replacement worker job. */
    private static final class Entry {
        private Texture texture;
        private TextureRegion region;
        private VisualSettings.Quality quality;
        private Future<TerrainPainter.Raster> pending;
        private VisualSettings.Quality pendingQuality;
        private List<DecorationGenerator.Decoration> decorations=List.of();
    }
    private final ChunkManager chunks;
    private final TerrainPainter painter;
    private final VisualSettings settings;
    private final Map<Chunk,Entry> entries=new LinkedHashMap<>();
    private final Consumer<Chunk> evictionListener=this::evict;
    private final ThreadPoolExecutor worker;
    private boolean disposed;
    public ChunkTextureCache(ChunkManager chunks,TerrainPainter painter,VisualSettings settings) {
        this.chunks=chunks;this.painter=painter;this.settings=settings;
        worker=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(settings.rasterQueueCapacity()),task->{
            Thread thread=new Thread(task,"ecosphere-terrain-painter");thread.setDaemon(true);return thread;
        });
        chunks.addEvictionListener(evictionListener);
    }
    /** Nonblocking request. Existing textures stay visible while a quality replacement is painted. */
    public Optional<TextureRegion> textureFor(Chunk chunk) {
        if(disposed)throw new IllegalStateException("Cache disposed");
        Entry entry=entries.computeIfAbsent(chunk,ignored->new Entry());var target=settings.quality();
        if(entry.pending!=null && entry.pendingQuality!=target)cancel(entry);
        if((entry.region==null || entry.quality!=target) && entry.pending==null) {
            try { entry.pendingQuality=target;entry.pending=worker.submit(()->painter.paint(chunk.chunkX(),chunk.chunkY(),target)); }
            catch(RejectedExecutionException busy) { /* Bounded queue: retry next frame without blocking. */ }
        }
        return Optional.ofNullable(entry.region);
    }
    /** Called only on the render thread; caps both Pixmap copies and GL uploads per frame. */
    public void retainRequests(Set<Chunk> visible) {
        for(var item:entries.entrySet())if(!visible.contains(item.getKey()))cancel(item.getValue());
    }
    public int uploadReady(int limit) {
        int uploaded=0;
        for(Entry entry:entries.values()) {
            if(entry.pending==null)continue;
            if(entry.pendingQuality!=settings.quality()) { cancel(entry);continue; }
            if(!entry.pending.isDone() || uploaded>=limit)continue;
            try {
                var raster=entry.pending.get();
                Pixmap pixels=new Pixmap(raster.width(),raster.width(),Pixmap.Format.RGBA8888);
                Texture texture;
                try {
                    for(int y=0;y<raster.width();y++)for(int x=0;x<raster.width();x++)pixels.drawPixel(x,y,raster.rgba()[y*raster.width()+x]);
                    texture=new Texture(pixels);texture.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
                } finally { pixels.dispose(); }
                if(entry.texture!=null)entry.texture.dispose();
                entry.texture=texture;entry.region=new TextureRegion(texture,settings.gutter(),settings.gutter(),Chunk.size()*raster.pixelsPerTile(),Chunk.size()*raster.pixelsPerTile());
                entry.quality=entry.pendingQuality;entry.decorations=raster.decorations();entry.pending=null;uploaded++;
            } catch(CancellationException cancelled) { entry.pending=null; }
            catch(InterruptedException interrupted) { Thread.currentThread().interrupt();return uploaded; }
            catch(ExecutionException failure) { throw new IllegalStateException("Terrain painting failed",failure.getCause()); }
        }
        return uploaded;
    }
    public List<DecorationGenerator.Decoration> decorations() {
        List<DecorationGenerator.Decoration> result=new ArrayList<>();
        for(Entry entry:entries.values())result.addAll(entry.decorations);
        return result;
    }
    private void cancel(Entry entry) {
        if(entry.pending!=null) { entry.pending.cancel(true);worker.remove((Runnable)entry.pending);entry.pending=null; }
    }
    private void evict(Chunk chunk) {
        Entry entry=entries.remove(chunk);if(entry==null)return;
        cancel(entry);if(entry.texture!=null)entry.texture.dispose();
    }
    @Override public void dispose() {
        if(disposed)return;disposed=true;chunks.removeEvictionListener(evictionListener);
        for(Entry entry:entries.values()) { cancel(entry);if(entry.texture!=null)entry.texture.dispose(); }
        entries.clear();worker.shutdownNow();
    }
}
