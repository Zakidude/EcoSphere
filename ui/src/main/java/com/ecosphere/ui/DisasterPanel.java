package com.ecosphere.ui;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.ecosphere.sim.*;
import com.ecosphere.sim.disaster.*;
import com.ecosphere.species.SpeciesType;
/** Demonstrates composition of weather and disaster commands in a dedicated sidebar page. */
public final class DisasterPanel extends Table {
    public DisasterPanel(Skin skin,Simulation simulation,WorldInteractionController tools) {
        top().left();pad(8);add(new Label("Force weather",skin)).left().row();
        SelectBox<String> weather=new SelectBox<>(skin);weather.setItems("Auto","CLEAR","RAIN","SNOW","DROUGHT","STORM");weather.setSelected(simulation.forcedWeather().map(Enum::name).orElse("Auto"));
        weather.addListener(new ChangeListener(){public void changed(ChangeEvent e,Actor a){simulation.forceWeather(weather.getSelected().equals("Auto")?null:WeatherType.valueOf(weather.getSelected()));}});
        add(weather).growX().height(28).padBottom(12).row();
        button("Drought",skin,()->simulation.triggerDisaster(new Drought(simulation)));
        button("Blizzard",skin,()->simulation.triggerDisaster(new Blizzard(simulation)));
        button("Wildfire: place on map",skin,()->tools.setTool(WorldInteractionController.Tool.WILDFIRE));
        button("Meteor: place on map",skin,()->tools.setTool(WorldInteractionController.Tool.METEOR));
        add(new Label("Plague species",skin)).left().padTop(12).row();
        SelectBox<SpeciesType> species=new SelectBox<>(skin);species.setItems(SpeciesType.values());add(species).growX().height(28).row();
        button("Plague (25%)",skin,()->simulation.triggerDisaster(new Plague(simulation,species.getSelected())));
    }
    private void button(String label,Skin skin,Runnable action){TextButton b=new TextButton(label,skin);b.getLabel().setFontScale(.85f);b.getLabel().setWrap(true);add(b).growX().height(30).padTop(5).row();b.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ClickListener(){public void clicked(com.badlogic.gdx.scenes.scene2d.InputEvent e,float x,float y){action.run();}});}
}
