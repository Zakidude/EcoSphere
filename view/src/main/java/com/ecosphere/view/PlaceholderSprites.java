package com.ecosphere.view;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.ecosphere.entity.AnimalState;
import com.ecosphere.species.*;
import java.util.*;

/** Demonstrates encapsulation of procedural bitmap artwork and shared texture ownership within view. */
public final class PlaceholderSprites {
    /** Demonstrates a closed vocabulary of generated head icons. */
    public enum Icon { HUNTING, FLEEING, HUNGRY, EATING, BABY }
    private static final int WIDTH=640, HEIGHT=352, FRAME_WIDTH=40, FRAME_HEIGHT=32;
    private PlaceholderSprites() { }

    /** All frames and utility art share one GPU page; disposing the atlas frees it. */
    public static TextureAtlas create() {
        Pixmap sheet=new Pixmap(WIDTH,HEIGHT,Pixmap.Format.RGBA8888);
        sheet.setBlending(Pixmap.Blending.None);
        List<String> names=new ArrayList<>(); List<Integer> indices=new ArrayList<>();
        int slot=0;
        for(SpeciesType species:SpeciesType.values()) {
            Set<String> seen=new HashSet<>();
            for(AnimalState state:AnimalState.values()) {
                AnimationDefinition def=AnimationDefinition.forState(state);
                if(!seen.add(def.atlasName())) { continue; }
                for(int frame=0;frame<def.frameCount();frame++) {
                    Pixmap art=frame(species,state,frame);
                    sheet.drawPixmap(art,(slot%16)*FRAME_WIDTH,(slot/16)*FRAME_HEIGHT);
                    art.dispose(); names.add(species.name().toLowerCase(Locale.ROOT)+"/"+def.atlasName());
                    indices.add(frame); slot++;
                }
            }
        }
        // Smooth radial alpha falloff instead of an opaque ellipse.
        for(int y=0;y<24;y++) {
            for(int x=0;x<64;x++) {
                double distance=Math.pow((x-31.5)/32,2)+Math.pow((y-11.5)/12,2);
                int alpha=(int)(Math.pow(Math.max(0,1-distance),2)*100);
                sheet.drawPixel(x,288+y,alpha);
            }
        }
        sheet.setColor(1,1,1,1); sheet.fillCircle(84,296,4);
        for(Icon icon:Icon.values()) { icon(sheet,100+icon.ordinal()*20,288,icon); }
        TextureAtlas atlas=new TextureAtlas();
        try {
            Texture texture=new Texture(sheet);
            texture.setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest);
            atlas.getTextures().add(texture);
            for(int i=0;i<names.size();i++) {
                var region=atlas.addRegion(names.get(i),texture,(i%16)*FRAME_WIDTH,(i/16)*FRAME_HEIGHT,FRAME_WIDTH,FRAME_HEIGHT);
                region.index=indices.get(i);
            }
            atlas.addRegion("shadow",texture,0,288,64,24);
            atlas.addRegion("dot",texture,80,292,9,9);
            for(Icon icon:Icon.values()) { atlas.addRegion("icon/"+icon.name().toLowerCase(Locale.ROOT),texture,100+icon.ordinal()*20,288,16,16); }
            return atlas;
        } finally { sheet.dispose(); }
    }

    /** CPU-only art generation also supports validation without an OpenGL context. */
    public static Pixmap frame(SpeciesType species,AnimalState state,int frame) {
        Pixmap p=new Pixmap(FRAME_WIDTH,FRAME_HEIGHT,Pixmap.Format.RGBA8888);
        int rgb=SpeciesConfig.forType(species).color();
        int body=(rgb<<8)|255;
        int dark=0x303630ff, cream=0xffefc7ff;
        boolean dead=state==AnimalState.DEAD;
        int bob=dead ? 0 : (frame%2);
        if(dead && (species==SpeciesType.GRASS || species==SpeciesType.TREE)) {
            p.setColor(species==SpeciesType.TREE ? 0x78563aff : body);
            p.fillRectangle(7,25-frame%2,27,3);
            if(species==SpeciesType.TREE) { ellipse(p,12,24,8,4,body); }
        } else if(species==SpeciesType.GRASS) {
            p.setColor(body);
            for(int i=0;i<5;i++) { p.fillTriangle(13+i*3,27,12+i*3,12-(i%2)*5,19+i*2,27); }
        } else if(species==SpeciesType.TREE) {
            p.setColor(0x78563aff); p.fillRectangle(18,14,5,15);
            ellipse(p,20,13,13,10,body); ellipse(p,14,10,8,7,0x337e46ff);
        } else if(dead) {
            ellipse(p,20,25,13,Math.max(3,6-frame),body);
            ellipse(p,31,25,5,3,body);
            p.setColor(dark); p.drawLine(31,23,34,26); p.drawLine(34,23,31,26);
        } else {
            int y=18-bob;
            // Legs alternate; run has a longer stride.
            int stride=(state==AnimalState.FLEEING || state==AnimalState.HUNTING) ? 3 : 2;
            int kick=(state==AnimalState.RESTING || state==AnimalState.EATING) ? 0 : (frame%2==0 ? stride : -stride);
            p.setColor(dark);
            p.fillRectangle(13+kick,y+3,3,8); p.fillRectangle(24-kick,y+3,3,8);
            switch(species) {
                case DEER -> {
                    ellipse(p,19,y,11,6,body); ellipse(p,29,y-4,4,6,body);
                    p.setColor(dark); p.drawLine(29,y-8,28,y-15); p.drawLine(28,y-13,25,y-15);
                    p.drawLine(31,y-8,33,y-14); p.drawLine(33,y-12,36,y-14);
                }
                case RABBIT -> {
                    ellipse(p,18,y+1,9,7,body); ellipse(p,28,y-3,6,6,body);
                    ellipse(p,26,y-11,2,7,body); ellipse(p,31,y-12,2,7,body);
                    ellipse(p,8,y+2,3,3,cream);
                }
                case WOLF -> {
                    ellipse(p,18,y,11,6,body); p.setColor(body);
                    p.fillTriangle(5,y,0,y-6,7,y-4); p.fillTriangle(25,y-3,35,y-2,28,y-9);
                    p.fillTriangle(25,y-5,25,y-12,29,y-6);
                }
                case FOX -> {
                    p.setColor(body); p.fillTriangle(13,y+3,0,y-8,2,y+5);
                    p.setColor(cream); p.fillTriangle(2,y+5,0,y-8,5,y);
                    ellipse(p,19,y,9,5,body); p.setColor(body); p.fillTriangle(25,y-6,37,y-1,26,y+3);
                    p.fillTriangle(27,y-5,27,y-12,31,y-5);
                }
                default -> throw new IllegalArgumentException("Unexpected animal shape");
            }
            p.setColor(dark); p.fillCircle(31,y-4,1);
            if(state==AnimalState.EATING) {
                p.setColor(frame%2==0 ? 0xa62c42ff : dark);
                p.fillRectangle(32,y,4,frame%2==0 ? 4 : 1);
            }
        }
        return p;
    }

    private static void ellipse(Pixmap p,int cx,int cy,int rx,int ry,int color) {
        p.setColor(color);
        for(int y=-ry;y<=ry;y++) {
            int dx=(int)(rx*Math.sqrt(Math.max(0,1-y*y/(double)(ry*ry))));
            p.drawLine(cx-dx,cy+y,cx+dx,cy+y);
        }
    }
    private static void icon(Pixmap p,int x,int y,Icon icon) {
        int[] colors={0xe96739ff,0xffe17aff,0xffa849ff,0x8ad46aff,0x9ee7ffff};
        p.setColor(0x152d3aee); p.fillCircle(x+8,y+8,7);
        p.setColor(colors[icon.ordinal()]);
        switch(icon) {
            case HUNTING -> { p.drawCircle(x+8,y+8,4); p.drawLine(x+3,y+8,x+13,y+8); p.drawLine(x+8,y+3,x+8,y+13); }
            case FLEEING -> { p.fillRectangle(x+7,y+3,3,7); p.fillRectangle(x+7,y+12,3,2); }
            case HUNGRY -> { p.drawCircle(x+8,y+8,4); p.drawLine(x+5,y+10,x+11,y+10); }
            case EATING -> { p.drawLine(x+5,y+3,x+5,y+13); p.drawLine(x+10,y+3,x+10,y+13); p.drawLine(x+3,y+6,x+7,y+6); }
            case BABY -> { p.fillCircle(x+8,y+8,4); p.setColor(0x152d3aff); p.drawPixel(x+7,y+7); p.drawPixel(x+10,y+7); }
        }
    }
}
