package com.ecosphere.view;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Array;
import com.ecosphere.entity.AnimalState;
import com.ecosphere.species.SpeciesType;
import java.util.*;

/** Demonstrates encapsulation of atlas replacement, per-state fallback, and GPU resource ownership. */
public final class SpriteSheetLoader implements Disposable {
    private final TextureAtlas supplied;
    private final TextureAtlas fallback;
    private final Map<SpeciesType,EnumMap<AnimalState,Animation<TextureRegion>>> animations=new EnumMap<>(SpeciesType.class);
    public SpriteSheetLoader() {
        this(Gdx.files.internal("sprites/creatures.atlas").exists()
                ? new TextureAtlas(Gdx.files.internal("sprites/creatures.atlas")) : null,PlaceholderSprites.create());
    }
    /** Takes ownership of both atlases; supplied regions override complete animation groups individually. */
    public SpriteSheetLoader(TextureAtlas supplied,TextureAtlas fallback) {
        this.supplied=supplied; this.fallback=Objects.requireNonNull(fallback);
        for(SpeciesType species:SpeciesType.values()) {
            var states=new EnumMap<AnimalState,Animation<TextureRegion>>(AnimalState.class);
            for(AnimalState state:AnimalState.values()) {
                var def=AnimationDefinition.forState(state);
                String name=species.name().toLowerCase(Locale.ROOT)+"/"+def.atlasName();
                Array<TextureAtlas.AtlasRegion> regions=supplied==null ? new Array<>() : supplied.findRegions(name);
                if(regions.isEmpty()) { regions=fallback.findRegions(name); }
                if(regions.isEmpty()) { throw new IllegalArgumentException("Missing fallback: "+name); }
                regions.sort(Comparator.comparingInt(region->region.index));
                int[] duration=regions.first().findValue("duration");
                float seconds=duration!=null && duration.length>0 && duration[0]>0 ? duration[0]/1000f : def.frameDuration();
                TextureRegion[] frames=new TextureRegion[regions.size];
                for(int i=0;i<regions.size;i++) { frames[i]=new TextureRegion(regions.get(i)); }
                Animation<TextureRegion> animation=new Animation<>(seconds,frames);
                animation.setPlayMode(def.looping() ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL);
                states.put(state,animation);
            }
            animations.put(species,states);
        }
    }
    public Animation<TextureRegion> animation(SpeciesType species,AnimalState state) { return animations.get(species).get(state); }
    public TextureRegion utility(String name) { return fallback.findRegion(name); }
    @Override public void dispose() { if(supplied!=null) { supplied.dispose(); } if(fallback!=supplied) { fallback.dispose(); } }
}


