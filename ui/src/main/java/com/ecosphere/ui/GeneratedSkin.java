package com.ecosphere.ui;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
/** Demonstrates encapsulation of a generated Scene2D design system and owned font/texture resources. */
public final class GeneratedSkin {
    private GeneratedSkin() { }
    public static Skin create() {
        Skin skin=new Skin(); BitmapFont font=new BitmapFont(); skin.add("default-font",font);
        Pixmap p=new Pixmap(1,1,Pixmap.Format.RGBA8888);p.setColor(Color.WHITE);p.fill();
        Texture pixel=new Texture(p);p.dispose();skin.add("pixel-texture",pixel);skin.add("pixel",new TextureRegion(pixel));
        Pixmap dot=new Pixmap(12,12,Pixmap.Format.RGBA8888);dot.setColor(Color.CLEAR);dot.fill();dot.setColor(Color.WHITE);dot.fillCircle(6,6,5);Texture dotTexture=new Texture(dot);dot.dispose();skin.add("dot-texture",dotTexture);skin.add("dot",new TextureRegion(dotTexture));
        skin.add("panel",skin.newDrawable("pixel",new Color(.055f,.105f,.13f,.96f)),Drawable.class);
        skin.add("input",skin.newDrawable("pixel",new Color(.13f,.22f,.26f,1)),Drawable.class);
        skin.add("accent",skin.newDrawable("pixel",new Color(.24f,.75f,.61f,1)),Drawable.class);
        skin.add("default",new Label.LabelStyle(font,new Color(.9f,.96f,.96f,1)));
        TextButton.TextButtonStyle button=new TextButton.TextButtonStyle();button.font=font;
        button.up=skin.getDrawable("input");button.over=skin.newDrawable("pixel",new Color(.19f,.32f,.36f,1));
        button.down=skin.newDrawable("pixel",new Color(.16f,.48f,.4f,1));button.checked=button.down;
        button.fontColor=Color.WHITE;button.disabledFontColor=Color.GRAY;skin.add("default",button);
        ProgressBar.ProgressBarStyle bar=new ProgressBar.ProgressBarStyle();bar.background=skin.newDrawable("pixel",new Color(.13f,.22f,.26f,1));
        bar.knobBefore=skin.newDrawable("pixel",new Color(.24f,.75f,.61f,1));
        ((com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable)bar.background).setMinHeight(12);
        ((com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable)bar.knobBefore).setMinHeight(12);skin.add("default-horizontal",bar);
        ScrollPane.ScrollPaneStyle scroll=new ScrollPane.ScrollPaneStyle();scroll.vScroll=skin.getDrawable("input");
        scroll.vScrollKnob=skin.getDrawable("accent");skin.add("default",scroll);
        List.ListStyle list=new List.ListStyle(font,Color.WHITE,Color.WHITE,skin.getDrawable("accent"));list.background=skin.getDrawable("panel");skin.add("default",list);
        SelectBox.SelectBoxStyle select=new SelectBox.SelectBoxStyle(font,Color.WHITE,skin.getDrawable("input"),scroll,list);skin.add("default",select);
        Window.WindowStyle window=new Window.WindowStyle(font,Color.WHITE,skin.getDrawable("panel"));skin.add("default",window);
        var cursor=skin.newDrawable("pixel",Color.WHITE);((com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable)cursor).setMinWidth(1);
        TextField.TextFieldStyle field=new TextField.TextFieldStyle(font,Color.WHITE,cursor,skin.getDrawable("input"),skin.getDrawable("input"));
        skin.add("default",field);
        return skin;
    }
    /** Keeps the exact world color readable even for dark tree swatches. */
    public static Stack speciesSwatch(Skin skin,com.ecosphere.species.SpeciesType type) {
        int rgb=com.ecosphere.view.VisualSettings.speciesColor(type);
        Image edge=new Image(skin.getDrawable("dot"));edge.setColor(.7f,.77f,.76f,1);
        Image center=new Image(skin.getDrawable("dot"));center.setColor(new Color((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f,1));
        return new Stack(edge,new Container<>(center).fill().pad(1));
    }
    public static void panel(Table panel,Skin skin,String title) {
        panel.setBackground(skin.getDrawable("panel"));panel.pad(12);panel.top().left();
        panel.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
        Label heading=new Label(title,skin);heading.setColor(.4f,.88f,.73f,1);heading.setAlignment(Align.left);
        panel.add(heading).growX().padBottom(10).row();
    }
}
