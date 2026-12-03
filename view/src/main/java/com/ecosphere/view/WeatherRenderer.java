package com.ecosphere.view;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.sim.*;

/** Demonstrates composition of generated art and capped screen-space effects, without simulation mutation. */
public final class WeatherRenderer implements Disposable {
    private final VisualSettings settings;
    private final WeatherVisualModel model;
    private final SpriteBatch batch=new SpriteBatch();
    private final Texture texture;
    private final TextureRegion pixel;
    private final TextureRegion smoke;
    private final Matrix4 projection=new Matrix4();
    private final long seed;
    private final float[] tintVertices=new float[20];
    private int particleCount;
    public WeatherRenderer(Simulation simulation,VisualSettings settings,long seed) {
        this.settings=settings;this.seed=seed;model=new WeatherVisualModel(simulation,settings);
        Pixmap pixmap=new Pixmap(64,32,Pixmap.Format.RGBA8888);pixmap.setColor(Color.CLEAR);pixmap.fill();
        pixmap.setColor(Color.WHITE);pixmap.fillRectangle(0,0,2,2);
        for(int y=0;y<28;y++)for(int x=0;x<28;x++) {
            double r=Math.hypot(x-13.5,y-13.5)/14;pixmap.setColor(1,1,1,(float)Math.pow(Math.max(0,1-r),1.5));pixmap.drawPixel(32+x,2+y);
        }
        texture=new Texture(pixmap);pixmap.dispose();texture.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
        pixel=new TextureRegion(texture,0,0,1,1);smoke=new TextureRegion(texture,32,2,28,28);
    }
    public void render(OrthographicCamera camera,float dt) {
        int width=Gdx.graphics.getWidth(),height=Gdx.graphics.getHeight();
        double worldWidth=camera.viewportWidth*camera.zoom,worldHeight=camera.viewportHeight*camera.zoom;
        model.update(camera.position.x,camera.position.y,worldWidth,worldHeight,dt);
        batch.setProjectionMatrix(projection.setToOrtho2D(0,0,width,height));batch.begin();
        float cellWidth=(float)width/settings.weatherColumns(),cellHeight=(float)height/settings.weatherRows();
        for(int row=0;row<settings.weatherRows();row++)for(int col=0;col<settings.weatherColumns();col++) {
            tint(col*cellWidth,row*cellHeight,cellWidth,cellHeight,width,height,WeatherType.STORM,.045f,.065f,.14f,settings.stormTintAlpha());
            tint(col*cellWidth,row*cellHeight,cellWidth,cellHeight,width,height,WeatherType.DROUGHT,.9f,.48f,.12f,settings.droughtTintAlpha());
        }
        double time=model.time();particleCount=0;
        int weatherBudget=settings.weatherParticleLimit()-settings.fireParticleBudget();
        for(int i=0;i<weatherBudget;i++) {
            float x=(float)fract(hash(i,1)+time*.12),y=(float)fract(hash(i,2)-time*settings.rainSpeed());
            float rain=model.weightAt(x,y,WeatherType.RAIN),storm=model.weightAt(x,y,WeatherType.STORM);
            if(rain+storm>.01f) {
                batch.setColor(.68f,.83f,1,Math.min(1,rain*.5f+storm*.8f));
                batch.draw(pixel,x*width,y*height,0,0,1.2f,13,1,1,16);particleCount++;
            } else {
                x=(float)fract(hash(i,1)+Math.sin(time*.6+i)*.025);y=(float)fract(hash(i,2)-time*settings.snowSpeed());
                float snow=model.weightAt(x,y,WeatherType.SNOW);
                if(snow>.01f) {float size=2+(float)hash(i,3)*3;batch.setColor(.94f,.97f,1,snow*.85f);batch.draw(smoke,x*width,y*height,size,size);particleCount++;}
            }
        }
        int perFire=model.fires().isEmpty() ? 0 : settings.fireParticleBudget()/model.fires().size();
        int fireIndex=0;
        for(var fire:model.fires()) {
            float centerX=(float)((fire.x()-camera.position.x)/worldWidth*width+width/2.0);
            float centerY=(float)((fire.y()-camera.position.y)/worldHeight*height+height/2.0);
            float radius=(float)(fire.radius()/worldWidth*width);
            for(int i=0;i<perFire;i++) {
                int index=i+fireIndex*settings.fireParticleBudget();
                double angle=hash(index,4)*Math.PI*2,r=Math.sqrt(hash(index,5));
                float life=(float)fract(hash(index,6)+time*(.65+hash(index,7)*.3));
                float x=centerX+(float)Math.cos(angle)*(float)r*radius,y=centerY+(float)Math.sin(angle)*(float)r*radius;
                if(i%3==0) {
                    float size=16+life*30;batch.setColor(.17f,.16f,.18f,fire.strength()*(1-life)*.5f);
                    batch.draw(smoke,x+life*14-size/2,y+life*60,size,size);
                } else {
                    float size=7+(1-life)*13;batch.setColor(1,.25f+(1-life)*.5f,.04f,fire.strength()*(1-life)*.9f);
                    batch.draw(smoke,x-size/2,y+life*25,size,size*1.8f);
                }
                particleCount++;
            }
            fireIndex++;
        }
        double pulse=(time+hash(0,8)*settings.lightningPeriod())%settings.lightningPeriod();
        float flash=(float)Math.max(0,1-pulse/settings.lightningDuration())*model.average(WeatherType.STORM)*.65f;
        if(flash>0) {batch.setColor(.85f,.91f,1,flash);batch.draw(pixel,0,0,width,height);}
        batch.setColor(Color.WHITE);batch.end();
    }
    public int particleCount() { return particleCount; }
    public WeatherVisualModel model() { return model; }
    private double hash(int index,int channel) {
        long v=seed+index*0x9e3779b97f4a7c15L+channel*0x632be59bd9b4e019L;
        v=(v^(v>>>30))*0xbf58476d1ce4e5b9L;v=(v^(v>>>27))*0x94d049bb133111ebL;return ((v^(v>>>31))>>>11)*0x1.0p-53;
    }
    private void tint(float x,float y,float width,float height,int screenWidth,int screenHeight,
            WeatherType type,float red,float green,float blue,float opacity) {
        vertex(0,x,y,screenWidth,screenHeight,type,red,green,blue,opacity);
        vertex(5,x,y+height,screenWidth,screenHeight,type,red,green,blue,opacity);
        vertex(10,x+width,y+height,screenWidth,screenHeight,type,red,green,blue,opacity);
        vertex(15,x+width,y,screenWidth,screenHeight,type,red,green,blue,opacity);
        batch.draw(texture,tintVertices,0,tintVertices.length);
    }
    private void vertex(int offset,float x,float y,int width,int height,WeatherType type,float red,float green,float blue,float opacity) {
        tintVertices[offset]=x;tintVertices[offset+1]=y;
        tintVertices[offset+2]=Color.toFloatBits(red,green,blue,model.weightAt(x/width,y/height,type)*opacity);
        tintVertices[offset+3]=(pixel.getU()+pixel.getU2())/2;tintVertices[offset+4]=(pixel.getV()+pixel.getV2())/2;
    }
    private static double fract(double value) { return value-Math.floor(value); }
    @Override public void dispose() { batch.dispose();texture.dispose(); }
}
