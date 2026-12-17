package com.ecosphere.view;
import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.sim.*;
import java.util.*;
/** Demonstrates snapshot-only composition of carcass sprites and a subtle seasonal tint. */
public final class EcologyRenderer implements Disposable {
    private final SpriteBatch batch=new SpriteBatch();private final Texture art,pixel;
    private List<SaveData.CarcassData> bodies=List.of();private Season season=Season.SPRING;
    public EcologyRenderer(){Pixmap p=new Pixmap(24,12,Pixmap.Format.RGBA8888);p.setColor(.9f,.86f,.73f,1);p.fillRectangle(4,5,16,2);for(int x=5;x<21;x+=4){p.fillCircle(x,3,2);p.fillCircle(x,8,2);}art=new Texture(p);p.dispose();p=new Pixmap(1,1,Pixmap.Format.RGBA8888);p.setColor(Color.WHITE);p.fill();pixel=new Texture(p);p.dispose();}
    public void acceptSnapshot(SaveData data){bodies=data.ecology().bodies();season=new SeasonSystem().at(data.simTime());}
    public void render(OrthographicCamera camera){batch.setProjectionMatrix(camera.combined);batch.begin();for(var c:bodies)if(c.energy()>0&&camera.frustum.boundsInFrustum((float)c.x(),(float)c.y(),0,(float)c.size(),(float)c.size(),0)){batch.setColor(1,1,1,(float)Math.max(.2,c.remaining()/SeasonEffects.carcassSeconds()));batch.draw(art,(float)c.x()-(float)c.size()/2,(float)c.y(),(float)c.size(),(float)c.size()/2);}batch.end();
        batch.setProjectionMatrix(new Matrix4().setToOrtho2D(0,0,Gdx.graphics.getWidth(),Gdx.graphics.getHeight()));batch.begin();switch(season){case SPRING->batch.setColor(.4f,.85f,.4f,.025f);case SUMMER->batch.setColor(1,.75f,.35f,.04f);case AUTUMN->batch.setColor(1,.45f,.15f,.055f);case WINTER->batch.setColor(.9f,.95f,1,.09f);}batch.draw(pixel,0,0,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());batch.end();}
    public void dispose(){batch.dispose();art.dispose();pixel.dispose();}
}
