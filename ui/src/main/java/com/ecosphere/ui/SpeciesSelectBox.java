package com.ecosphere.ui;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.ecosphere.species.SpeciesType;
import com.ecosphere.view.VisualSettings;
/** Demonstrates encapsulation of exact species-color swatches in both selected and popup spawn entries. */
public final class SpeciesSelectBox extends SelectBox<SpeciesType> {
    private final Skin skin;
    public SpeciesSelectBox(Skin skin) { super(skin);this.skin=skin;setItems(SpeciesType.values());setMaxListCount(10); }
    private void swatch(Batch batch,SpeciesType item,float x,float y) {
        float saved=batch.getPackedColor();batch.setColor(.75f,.8f,.8f,1);skin.getDrawable("pixel").draw(batch,x,y-11,9,9);
        int rgb=VisualSettings.speciesColor(item);batch.setColor((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f,1);skin.getDrawable("pixel").draw(batch,x+1,y-10,7,7);batch.setPackedColor(saved);
    }
    @Override protected GlyphLayout drawItem(Batch batch,BitmapFont font,SpeciesType item,float x,float y,float width) {
        swatch(batch,item,x,y);return super.drawItem(batch,font,item,x+12,y,width-12);
    }
    @Override protected SelectBoxScrollPane<SpeciesType> newScrollPane() {
        return new SelectBoxScrollPane<>(this) {
            @Override protected com.badlogic.gdx.scenes.scene2d.ui.List<SpeciesType> newList() {
                return new com.badlogic.gdx.scenes.scene2d.ui.List<>(SpeciesSelectBox.this.getStyle().listStyle) {
                    @Override protected GlyphLayout drawItem(Batch batch,BitmapFont font,int index,SpeciesType item,float x,float y,float width) {
                        swatch(batch,item,x,y);return super.drawItem(batch,font,index,item,x+12,y,width-12);
                    }
                };
            }
        };
    }
}
