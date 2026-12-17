package com.ecosphere.view;
import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.ecosphere.entity.AnimalState;
import com.ecosphere.species.SpeciesType;
import java.lang.reflect.Proxy;
import java.util.*;
import org.junit.jupiter.api.*;

/** Demonstrates atlas/resource encapsulation and CPU-generated art validation using recorded GL calls. */
class SpriteSheetLoaderTest {
    private GL20 previousGl,previousGl20;
    private Graphics previousGraphics;
    private int generated;
    private final List<Integer> deleted=new ArrayList<>();
    @BeforeEach void setup() {
        GdxNativesLoader.load(); previousGl=Gdx.gl; previousGl20=Gdx.gl20; previousGraphics=Gdx.graphics;
        Gdx.graphics=(Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(),new Class<?>[]{Graphics.class},
                (proxy,method,args)->{ if(method.getName().equals("supportsExtension"))return false; throw new UnsupportedOperationException(method.getName()); });
        Gdx.gl=(GL20)Proxy.newProxyInstance(GL20.class.getClassLoader(),new Class<?>[]{GL20.class},(proxy,method,args)->{
            if(method.getName().equals("glGenTexture"))return ++generated;
            if(method.getName().equals("glDeleteTexture"))deleted.add((int)args[0]);
            if(method.getReturnType()==void.class)return null;
            throw new UnsupportedOperationException(method.getName());
        }); Gdx.gl20=Gdx.gl;
    }
    @AfterEach void restore() { Gdx.gl=previousGl; Gdx.gl20=previousGl20; Gdx.graphics=previousGraphics; }
    @Test void fallbackCoversEverySpeciesStateAndUsesOneOwnedTexturePage() {
        var fallback=PlaceholderSprites.create(); var loader=new SpriteSheetLoader(null,fallback);
        assertEquals(1,generated);
        for(var species:SpeciesType.values()) {
            for(var state:AnimalState.values()) {
                var animation=loader.animation(species,state); var def=AnimationDefinition.forState(state);
                assertEquals(def.frameCount(),animation.getKeyFrames().length);
                assertEquals(def.frameDuration(),animation.getFrameDuration());
                assertEquals(Texture.TextureFilter.Nearest,animation.getKeyFrame(0).getTexture().getMinFilter());
                if(state==AnimalState.DEAD)assertSame(animation.getKeyFrames()[def.frameCount()-1],animation.getKeyFrame(100));
            }
        }
        assertNotNull(loader.utility("shadow")); assertNotNull(loader.utility("dot"));
        for(var icon:PlaceholderSprites.Icon.values())assertNotNull(loader.utility("icon/"+icon.name().toLowerCase(Locale.ROOT)));
        loader.dispose(); assertEquals(1,deleted.size());
    }
    @Test void partialAtlasOverridesFrameCountDurationAndIndicesWhileOtherSpeciesFallBack() {
        TextureAtlas fallback=PlaceholderSprites.create(), art=new TextureAtlas();
        Texture texture=fallback.getTextures().first();
        var second=art.addRegion("rabbit/walk",texture,0,0,40,32); second.index=1;
        var first=art.addRegion("rabbit/walk",texture,40,0,40,32); first.index=0;
        first.names=new String[]{"duration"}; first.values=new int[][]{{75}};
        // The supplied test atlas borrows the fallback page. Avoid giving two owners that same texture.
        art.getTextures().clear();
        SpriteSheetLoader loader=new SpriteSheetLoader(art,fallback);
        var walk=loader.animation(SpeciesType.RABBIT,AnimalState.WANDERING);
        assertEquals(2,walk.getKeyFrames().length); assertEquals(.075f,walk.getFrameDuration(),1e-6);
        assertEquals(first.getU(),walk.getKeyFrame(0).getU());
        assertEquals(4,loader.animation(SpeciesType.WOLF,AnimalState.HUNTING).getKeyFrames().length);
        assertFalse(first.isFlipX()); // Region mirroring is per draw, never a mutation of atlas data.
        loader.dispose(); assertEquals(1,deleted.size());
    }
    @Test void generatedSpeciesShapesAndWalkEatDeathPosesAreDistinct() {
        Set<Integer> silhouettes=new HashSet<>();
        for(var species:SpeciesType.values()) {
            Pixmap p=PlaceholderSprites.frame(species,AnimalState.WANDERING,0);
            byte[] pixels=new byte[p.getPixels().remaining()]; p.getPixels().get(pixels);
            assertTrue(silhouettes.add(Arrays.hashCode(pixels))); p.dispose();
        }
        for(var state:new AnimalState[]{AnimalState.WANDERING,AnimalState.EATING,AnimalState.DEAD}) {
            Pixmap a=PlaceholderSprites.frame(SpeciesType.RABBIT,state,0),b=PlaceholderSprites.frame(SpeciesType.RABBIT,state,1);
            byte[] first=new byte[a.getPixels().remaining()],second=new byte[b.getPixels().remaining()];
            a.getPixels().get(first);b.getPixels().get(second);assertFalse(Arrays.equals(first,second));a.dispose();b.dispose();
        }
    }
    @Test void drinkingAndSleepingHaveDistinctGeneratedPoses() {
        var hashes=new HashSet<Integer>();
        for(var state:new AnimalState[]{AnimalState.WANDERING,AnimalState.DRINKING,AnimalState.SLEEPING}) {
            var p=PlaceholderSprites.frame(SpeciesType.RABBIT,state,0);byte[] pixels=new byte[p.getPixels().remaining()];p.getPixels().get(pixels);assertTrue(hashes.add(Arrays.hashCode(pixels)));p.dispose();
        }
        assertEquals("drink",AnimationDefinition.forState(AnimalState.DRINKING).atlasName());assertEquals("sleep",AnimationDefinition.forState(AnimalState.SLEEPING).atlasName());
    }
    @Test void defaultLoaderReadsAnAtlasFileAndItsPageWithoutJavaConfiguration(@org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) throws Exception {
        Pixmap page=new Pixmap(80,32,Pixmap.Format.RGBA8888); page.setColor(1,1,1,1); page.fill();
        com.badlogic.gdx.graphics.PixmapIO.writePNG(new com.badlogic.gdx.files.FileHandle(directory.resolve("creatures.png").toFile()),page);
        page.dispose();
        java.nio.file.Files.writeString(directory.resolve("creatures.atlas"),"""
                creatures.png
                size: 80,32
                format: RGBA8888
                filter: Nearest,Nearest
                repeat: none
                rabbit/walk
                  bounds: 0,0,40,32
                  index: 0
                  duration: 90
                rabbit/walk
                  bounds: 40,0,40,32
                  index: 1
                """);
        com.badlogic.gdx.Files previousFiles=Gdx.files;
        Gdx.files=(com.badlogic.gdx.Files)Proxy.newProxyInstance(com.badlogic.gdx.Files.class.getClassLoader(),
                new Class<?>[]{com.badlogic.gdx.Files.class},(proxy,method,args)->{
                    if(method.getName().equals("internal"))return new com.badlogic.gdx.files.FileHandle(directory.resolve("creatures.atlas").toFile());
                    throw new UnsupportedOperationException(method.getName());
                });
        try {
            SpriteSheetLoader loader=new SpriteSheetLoader();
            try {
                var animation=loader.animation(SpeciesType.RABBIT,AnimalState.WANDERING);
                assertEquals(2,animation.getKeyFrames().length); assertEquals(.09f,animation.getFrameDuration(),1e-6);
                assertEquals(4,loader.animation(SpeciesType.FOX,AnimalState.HUNTING).getKeyFrames().length);
            } finally { loader.dispose(); }
            assertEquals(2,deleted.size());
        } finally { Gdx.files=previousFiles; }
    }
}
