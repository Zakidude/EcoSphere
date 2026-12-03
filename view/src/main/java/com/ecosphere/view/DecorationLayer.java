package com.ecosphere.view;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.utils.Disposable;
import java.util.*;
/** Demonstrates view-only composition of deterministic prop data, generated art, culling and sun shadows. */
public final class DecorationLayer implements Disposable {
    private final ChunkTextureCache chunks;
    private final VisualSettings settings;
    private final Texture texture;
    private final Map<DecorationGenerator.Kind,TextureRegion> regions=new EnumMap<>(DecorationGenerator.Kind.class);
    private final TextureRegion shadow;
    public DecorationLayer(ChunkTextureCache chunks,VisualSettings settings) {
        this.chunks=chunks;this.settings=settings;
        Pixmap art=new Pixmap(256,96,Pixmap.Format.RGBA8888);art.setBlending(Pixmap.Blending.None);
        for(var kind:DecorationGenerator.Kind.values()) {
            int x=kind.ordinal()*40;
            switch(kind) {
                case TREE -> {
                    art.setColor(0x765138ff);art.fillRectangle(x+18,26,5,16);
                    art.setColor(0x265e3eff);art.fillCircle(x+20,19,14);art.fillCircle(x+12,25,10);art.fillCircle(x+29,25,10);
                    art.setColor(0x3d7e4aff);art.fillCircle(x+16,15,9);
                }
                case CACTUS -> {
                    art.setColor(0x386c46ff);art.fillRectangle(x+17,10,7,32);art.fillCircle(x+20,11,3);
                    art.fillRectangle(x+9,23,12,5);art.fillRectangle(x+8,16,5,11);
                    art.fillRectangle(x+22,29,10,5);art.fillRectangle(x+28,21,5,12);
                    art.setColor(0x77a15bff);art.drawLine(x+19,13,x+19,39);
                }
                case ROCK -> {
                    art.setColor(0x6a707aff);art.fillTriangle(x+4,40,x+13,21,x+29,40);art.fillTriangle(x+13,21,x+27,24,x+36,40);
                    art.setColor(0x9b9e9fff);art.fillTriangle(x+13,21,x+27,24,x+23,35);
                }
                case FLOWERS -> {
                    art.setColor(0x44764fff);
                    for(int i=0;i<4;i++) { int fx=x+8+i*7;art.drawLine(fx,40,fx,31-i%2*4);art.setColor(i%2==0 ? 0xf0c26aff : 0xe3a0baff);art.fillCircle(fx,30-i%2*4,2);art.setColor(0x44764fff); }
                }
                case SNOW -> { art.setColor(0xe4ece9dd);art.fillCircle(x+13,36,8);art.fillCircle(x+25,36,10);art.setColor(0xfcfff4ff);art.fillCircle(x+18,33,6); }
            }
        }
        for(int y=0;y<24;y++)for(int x=0;x<64;x++) {
            double distance=Math.pow((x-31.5)/32,2)+Math.pow((y-11.5)/12,2);
            art.drawPixel(x,64+y,(int)(Math.pow(Math.max(0,1-distance),2)*120));
        }
        texture=new Texture(art);art.dispose();texture.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
        for(var kind:DecorationGenerator.Kind.values())regions.put(kind,new TextureRegion(texture,kind.ordinal()*40,0,40,48));
        shadow=new TextureRegion(texture,0,64,64,24);
    }
    public List<DecorationGenerator.Decoration> visible(com.badlogic.gdx.graphics.OrthographicCamera camera) {
        if(settings.quality()==VisualSettings.Quality.LOW || camera.zoom>settings.propMaxZoom())return List.of();
        var result=new ArrayList<DecorationGenerator.Decoration>();
        for(var prop:chunks.decorations())if(camera.frustum.boundsInFrustum((float)prop.x(),(float)prop.y(),0,prop.size(),prop.size()*1.5f,0))result.add(prop);
        return result;
    }
    public void draw(SpriteBatch batch,DecorationGenerator.Decoration prop,DayNightLighting.Light light) {
        float x=(float)prop.x(),y=(float)prop.y(),size=prop.size();
        float length=size*settings.shadowLength(),width=size*settings.shadowWidth();
        float angle=(float)Math.toDegrees(Math.atan2(light.shadowY(),light.shadowX()));
        batch.setColor(1,1,1,light.shadowStrength()*settings.shadowOpacity());
        batch.draw(shadow,x-size*.15f,y-width/2,size*.15f,width/2,length,width,1,1,angle);
        batch.setColor(light.red(),light.green(),light.blue(),1);
        batch.draw(regions.get(prop.kind()),x-size/2,y-size*.18f,size,size*1.2f);
    }
    @Override public void dispose() { texture.dispose(); }
}
