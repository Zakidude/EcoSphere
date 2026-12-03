package com.ecosphere.ui;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.sim.Simulation;
import com.ecosphere.species.*;
import java.util.Locale;
/** Demonstrates composition of a population Observer with a live Scene2D chart and automatic axes. */
public final class PopulationGraph extends Table implements Disposable {
    private final PopulationGraphModel model;
    private final ShapeRenderer shapes=new ShapeRenderer();
    public PopulationGraph(Skin skin,Simulation simulation) {
        model=new PopulationGraphModel(simulation);GeneratedSkin.panel(this,skin,"POPULATION / LAST 10 SIM MINUTES [G]");
        Table legend=new Table();int i=0;
        for(var type:SpeciesType.values()) {
            Label label=new Label(type.name(),skin);label.setColor(color(type));legend.add(label).expandX().left().padRight(6);
            if(++i%3==0)legend.row();
        }
        add(legend).growX().padBottom(4).row();add(new Label("Orange line = disaster start",skin)).left().row();add(new Plot(skin)).grow();
    }
    private static Color color(SpeciesType type) {
        int rgb=SpeciesConfig.forType(type).color();Color value=new Color(((rgb>>16)&255)/255f,((rgb>>8)&255)/255f,(rgb&255)/255f,1);
        if(value.r+value.g+value.b<1)value.lerp(Color.WHITE,.4f);
        return value;
    }
    /** Encapsulates chart geometry while restoring Scene2D's batch after custom line drawing. */
    private final class Plot extends Widget {
        private final Skin skin;
        private Plot(Skin skin) { this.skin=skin; }
        @Override public void draw(Batch batch,float parentAlpha) {
            var data=model.data();Vector2 origin=localToStageCoordinates(new Vector2());
            float left=origin.x+35,bottom=origin.y+24,width=Math.max(1,getWidth()-45),height=Math.max(1,getHeight()-34);
            batch.end();shapes.setProjectionMatrix(getStage().getCamera().combined);shapes.setTransformMatrix(new Matrix4());
            shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(.25f,.37f,.4f,1);shapes.rect(left,bottom,width,height);
            for(int i=1;i<=3;i++)shapes.line(left,bottom+height*i/4,left+width,bottom+height*i/4);
            for(var type:SpeciesType.values()) {
                shapes.setColor(color(type));
                var samples=data.samples();
                for(int i=1;i<samples.size();i++) {
                    var a=samples.get(i-1);var b=samples.get(i);
                    float x0=left+(float)Math.clamp((a.time()-data.start())/(data.end()-data.start()),0,1)*width;
                    float x1=left+(float)Math.clamp((b.time()-data.start())/(data.end()-data.start()),0,1)*width;
                    float y0=bottom+(float)(a.counts().get(type)/data.maximum())*height;
                    float y1=bottom+(float)(b.counts().get(type)/data.maximum())*height;
                    shapes.line(x0,y0,x1,y1);
                }
            }
            shapes.setColor(1,.52f,.22f,1);
            for(var event:data.disasters()) {
                float x=left+(float)((event.time()-data.start())/(data.end()-data.start()))*width;shapes.line(x,bottom,x,bottom+height);
            }
            shapes.end();batch.begin();
            var font=skin.getFont("default-font");font.setColor(.75f,.85f,.85f,1);
            font.draw(batch,"0",origin.x+12,bottom+6);
            font.draw(batch,String.format(Locale.ROOT,"%.0f",data.maximum()),origin.x,bottom+height);
            font.draw(batch,String.format(Locale.ROOT,"%.0fs",data.start()),left,bottom-6);
            font.draw(batch,String.format(Locale.ROOT,"%.0fs",data.end()),left+width-40,bottom-6);
            int marker=0;
            font.setColor(1,.65f,.35f,1);
            for(var event:data.disasters()) {
                float x=left+(float)((event.time()-data.start())/(data.end()-data.start()))*width;
                font.draw(batch,event.disasterName(),Math.min(x+3,left+Math.max(0,width-110)),bottom+height-14*(marker++%3));
            }
            font.setColor(Color.WHITE);
        }
    }
    @Override public void dispose() { model.close();shapes.dispose(); }
}
