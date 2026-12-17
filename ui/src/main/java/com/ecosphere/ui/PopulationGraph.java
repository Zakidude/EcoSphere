package com.ecosphere.ui;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.utils.Disposable;
import com.ecosphere.sim.Simulation;
import com.ecosphere.species.*;
import com.ecosphere.view.VisualSettings;
import java.util.*;
/** Demonstrates an Observer chart with independent species groups and linear/logarithmic projections. */
public final class PopulationGraph extends Table implements Disposable {
    private final PopulationGraphModel model;
    private final ShapeRenderer shapes=new ShapeRenderer();
    private final Skin skin;
    private final Table legend=new Table();
    private boolean plants,log;
    public PopulationGraph(Skin skin,Simulation simulation) {
        this.skin=skin;model=new PopulationGraphModel(simulation);setBackground(skin.getDrawable("panel"));pad(5);top();
        Table header=new Table();TextButton group=new TextButton("Animals",skin),scale=new TextButton("Linear",skin),close=new TextButton("G",skin);
        header.add(new Label("Population",skin)).expandX().left();header.add(group).width(65).height(24).padRight(3);header.add(scale).width(50).height(24).padRight(3);header.add(close).width(20).height(24);
        on(group,()->{plants=!plants;group.setText(plants?"Plants":"Animals");rebuildLegend();});on(scale,()->{log=!log;scale.setText(log?"Log":"Linear");});on(close,()->setVisible(false));
        add(header).growX().row();add(legend).growX().padTop(3).row();add(new Plot()).grow();rebuildLegend();
    }
    private Set<SpeciesType> types(){return plants?EnumSet.of(SpeciesType.GRASS,SpeciesType.TREE,SpeciesType.SHRUB):EnumSet.of(SpeciesType.DEER,SpeciesType.RABBIT,SpeciesType.WOLF,SpeciesType.FOX,SpeciesType.CAMEL,SpeciesType.GOAT,SpeciesType.POLAR_BEAR,SpeciesType.VULTURE);}
    private static Color color(SpeciesType type){int rgb=VisualSettings.speciesColor(type);return new Color((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f,1);}
    private void rebuildLegend(){legend.clearChildren();int column=0;for(var type:types()){if(column++==4)legend.row();var dot=GeneratedSkin.speciesSwatch(skin,type);legend.add(dot).size(7).padRight(3);Label label=new Label(type.name().substring(0,1)+type.name().substring(1).toLowerCase(Locale.ROOT).replace('_',' '),skin);label.setFontScale(.85f);legend.add(label).padRight(6).left();}}
    private static void on(TextButton button,Runnable action){button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ClickListener(){public void clicked(com.badlogic.gdx.scenes.scene2d.InputEvent e,float x,float y){action.run();}});}
    public static double fraction(double count,double maximum,boolean logarithmic){return logarithmic?Math.log1p(count)/Math.log1p(maximum):count/maximum;}
    /** Encapsulates chart drawing while restoring the Scene2D batch and font state. */
    private final class Plot extends Widget {
        public void draw(Batch batch,float alpha){
            var data=model.data();var visible=types();double max=data.maximumFor(visible);Vector2 origin=localToStageCoordinates(new Vector2());
            float left=origin.x+32,bottom=origin.y+18,width=Math.max(1,getWidth()-37),height=Math.max(1,getHeight()-24);
            batch.end();shapes.setProjectionMatrix(getStage().getCamera().combined);shapes.setTransformMatrix(new Matrix4());shapes.begin(ShapeRenderer.ShapeType.Line);
            shapes.setColor(.35f,.45f,.47f,1);shapes.rect(left,bottom,width,height);shapes.line(left,bottom+height/2,left+width,bottom+height/2);
            for(var type:visible){shapes.setColor(color(type));var samples=data.samples();for(int i=1;i<samples.size();i++){
                var a=samples.get(i-1);var b=samples.get(i);
                float x0=left+(float)Math.clamp((a.time()-data.start())/(data.end()-data.start()),0,1)*width,x1=left+(float)Math.clamp((b.time()-data.start())/(data.end()-data.start()),0,1)*width;
                shapes.line(x0,bottom+(float)fraction(a.counts().get(type),max,log)*height,x1,bottom+(float)fraction(b.counts().get(type),max,log)*height);
            }}
            shapes.setColor(1,.55f,.2f,1);for(var event:data.disasters()){float x=left+(float)((event.time()-data.start())/(data.end()-data.start()))*width;shapes.line(x,bottom,x,bottom+height);}
            double seasonLength=com.ecosphere.sim.SeasonEffects.daysPerSeason()*com.ecosphere.sim.SeasonEffects.daySeconds();
            shapes.setColor(.55f,1,.65f,1);for(double t=Math.max(seasonLength,Math.ceil(data.start()/seasonLength)*seasonLength);t<=data.end();t+=seasonLength){float x=left+(float)((t-data.start())/(data.end()-data.start()))*width;shapes.line(x,bottom,x,bottom+height);}
            shapes.end();batch.begin();var font=skin.getFont("default-font");font.setColor(.85f,.9f,.9f,1);font.draw(batch,"0",origin.x+8,bottom+5);font.draw(batch,String.format(Locale.ROOT,"%.0f",max),origin.x,bottom+height);
            font.draw(batch,String.format(Locale.ROOT,"%.0fs",data.start()),left,bottom-3);font.draw(batch,String.format(Locale.ROOT,"%.0fs",data.end()),left+width-40,bottom-3);
            font.setColor(.55f,1,.65f,1);for(double t=Math.max(seasonLength,Math.ceil(data.start()/seasonLength)*seasonLength);t<=data.end();t+=seasonLength){float x=left+(float)((t-data.start())/(data.end()-data.start()))*width;font.draw(batch,new com.ecosphere.sim.SeasonSystem().at(t).name(),Math.min(x+2,left+Math.max(0,width-75)),bottom+height-25);}
            font.setColor(1,.7f,.35f,1);int row=0;for(var event:data.disasters()){float x=left+(float)((event.time()-data.start())/(data.end()-data.start()))*width;font.draw(batch,event.disasterName(),Math.min(x+2,left+Math.max(0,width-95)),bottom+height-13*(row++%2));}font.setColor(Color.WHITE);
        }
    }
    public void dispose(){model.close();shapes.dispose();}
}
