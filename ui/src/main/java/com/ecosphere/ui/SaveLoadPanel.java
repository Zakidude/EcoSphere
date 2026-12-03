package com.ecosphere.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.ecosphere.sim.SaveService;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Demonstrates composition of slot metadata and application Commands, without owning a simulation or files. */
public final class SaveLoadPanel extends Table {
    private final WorldActions actions;
    private final com.badlogic.gdx.scenes.scene2d.ui.List<String> slots;
    private java.util.List<SaveService.SlotInfo> displayed=java.util.List.of();
    private final DateTimeFormatter timestamp=DateTimeFormatter.ofPattern("MM-dd HH:mm",Locale.ROOT).withZone(ZoneId.systemDefault());
    public SaveLoadPanel(Skin skin,WorldActions actions,String seed) {
        this.actions=actions;top().left();
        add(new Label("SAVE / LOAD",skin)).left().padTop(12).row();
        add(new Label("F5 / F9: quick slot 1",skin)).left().padTop(4).row();
        var style=new com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle(skin.get(com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle.class));
        style.background=skin.getDrawable("input");slots=new com.badlogic.gdx.scenes.scene2d.ui.List<>(style);
        add(slots).growX().height(66).padTop(5).row();
        Table buttons=new Table();TextButton save=new TextButton("Save",skin),load=new TextButton("Load",skin);
        buttons.add(save).growX().height(30).padRight(4);buttons.add(load).growX().height(30);
        on(save,()->actions.save(slots.getSelectedIndex()+1));on(load,()->actions.load(slots.getSelectedIndex()+1));
        add(buttons).growX().padTop(5).row();add(new Label("NEW WORLD",skin)).left().padTop(12).row();
        TextField input=new TextField(seed,skin);input.setMessageText("Signed 64-bit seed");input.setMaxLength(20);
        input.setTextFieldFilter((field,c)->c=='-' || c>='0' && c<='9');
        add(input).growX().height(30).padTop(4).row();
        Table worldButtons=new Table();TextButton random=new TextButton("Random",skin),create=new TextButton("New World",skin);
        worldButtons.add(random).growX().height(30).padRight(4);worldButtons.add(create).growX().height(30);
        on(random,()->input.setText(actions.randomSeed()));on(create,()->actions.newWorld(input.getText()));
        add(worldButtons).growX().padTop(5).row();refresh();slots.setSelectedIndex(Math.clamp(actions.selectedSlot()-1,0,2));
    }
    private static void on(TextButton button,Runnable action) {
        button.addListener(new ChangeListener(){@Override public void changed(ChangeEvent event,Actor actor){action.run();}});
    }
    public void refresh() {
        var current=actions.slots();if(current.equals(displayed)&&slots.getItems().size==3)return;displayed=java.util.List.copyOf(current);
        int selected=Math.max(0,slots.getSelectedIndex());String[] labels=new String[3];
        for(int index=0;index<labels.length;index++) {
            int slot=index+1;var data=current.stream().filter(info->info.slot()==slot).findFirst().orElse(null);
            labels[index]=data==null||!data.exists() ? slot+"  Empty" : data.error()!=null ? slot+"  Invalid save (Load for details)"
                    : String.format(Locale.ROOT,"%d  %s  %.1fs",slot,timestamp.format(Instant.parse(data.savedAt())),data.simTime());
        }
        slots.setItems(labels);slots.setSelectedIndex(Math.min(selected,2));
    }
}
