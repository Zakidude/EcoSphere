package com.ecosphere.ui;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.ecosphere.sim.*;
import com.ecosphere.sim.disaster.*;
import com.ecosphere.species.SpeciesType;
import java.util.*;
import java.util.List;
/** Demonstrates composition of captured Scene2D controls with simulation and disaster Commands. */
public final class ControlPanel extends Table {
    private final Simulation simulation;
    private final WorldInteractionController tools;
    private final TextButton pause;
    private final Map<Double,TextButton> speeds=new LinkedHashMap<>();
    private final Map<WorldInteractionController.Tool,TextButton> modes=new EnumMap<>(WorldInteractionController.Tool.class);
    private final Label message;
    private final Label weather;
    private final SaveLoadPanel saves;
    public ControlPanel(Skin skin,Simulation simulation,WorldInteractionController tools) {
        this(skin,simulation,tools,null);
    }
    public ControlPanel(Skin skin,Simulation simulation,WorldInteractionController tools,WorldActions actions) {
        this.simulation=simulation;this.tools=tools;GeneratedSkin.panel(this,skin,"CONTROLS [TAB]");
        Table content=new Table();content.top().left();
        pause=new TextButton("Pause [SPACE]",skin);content.add(pause).growX().height(30).row();on(pause,simulation::togglePause);
        Table speedRow=new Table();
        for(double speed:new double[]{.5,1,2,4,8}) {
            TextButton button=new TextButton(speed==.5 ? "0.5x" : (int)speed+"x",skin);speeds.put(speed,button);
            speedRow.add(button).growX().height(29).padRight(3);on(button,()->simulation.setSpeed(speed));
        }
        content.add(speedRow).growX().padTop(6).row();
        SelectBox<SpeciesType> species=new SelectBox<>(skin);species.setItems(SpeciesType.values());species.setSelected(tools.spawnSpecies());
        content.add(species).growX().height(30).padTop(10).row();
        species.addListener(new ChangeListener(){@Override public void changed(ChangeEvent event,Actor actor){tools.setSpawnSpecies(species.getSelected());tools.setTool(WorldInteractionController.Tool.SPAWN);}});
        Table modeRow=new Table();
        for(var mode:List.of(WorldInteractionController.Tool.SELECT,WorldInteractionController.Tool.SPAWN,WorldInteractionController.Tool.REMOVE)) {
            TextButton button=new TextButton(mode.name().substring(0,1)+mode.name().substring(1).toLowerCase(Locale.ROOT),skin);
            modes.put(mode,button);modeRow.add(button).growX().height(30).padRight(3);on(button,()->tools.setTool(mode));
        }
        content.add(modeRow).growX().padTop(6).row();message=new Label("",skin);message.setWrap(true);
        content.add(message).growX().height(42).padTop(7).row();
        weather=new Label("",skin);weather.setWrap(true);content.add(weather).growX().height(38).row();
        content.add(new Label("Force weather (Auto = natural)",skin)).left().padTop(5).row();
        SelectBox<String> force=new SelectBox<>(skin);force.setItems("Auto","CLEAR","RAIN","SNOW","DROUGHT","STORM");
        force.setSelected(simulation.forcedWeather().map(Enum::name).orElse("Auto"));
        force.addListener(new ChangeListener(){@Override public void changed(ChangeEvent event,Actor actor){simulation.forceWeather(force.getSelected().equals("Auto") ? null : WeatherType.valueOf(force.getSelected()));}});
        content.add(force).growX().height(30).row();
        content.add(new Label("DISASTERS",skin)).left().padTop(12).row();
        Table weatherButtons=new Table();
        TextButton drought=new TextButton("Drought",skin),blizzard=new TextButton("Blizzard",skin);
        weatherButtons.add(drought).growX().height(30).padRight(4);weatherButtons.add(blizzard).growX().height(30);
        on(drought,()->simulation.triggerDisaster(new Drought(simulation)));on(blizzard,()->simulation.triggerDisaster(new Blizzard(simulation)));
        content.add(weatherButtons).growX().row();
        Table areas=new Table();
        for(var mode:List.of(WorldInteractionController.Tool.WILDFIRE,WorldInteractionController.Tool.METEOR)) {
            TextButton button=new TextButton(mode==WorldInteractionController.Tool.WILDFIRE ? "Wildfire" : "Meteor",skin);modes.put(mode,button);
            areas.add(button).growX().height(30).padRight(4);on(button,()->tools.setTool(mode));
        }
        content.add(areas).growX().padTop(5).row();
        content.add(new Label("Wildfire / Meteor: click map",skin)).left().padTop(4).row();
        SelectBox<SpeciesType> plagueSpecies=new SelectBox<>(skin);plagueSpecies.setItems(SpeciesType.values());
        content.add(plagueSpecies).growX().height(30).padTop(8).row();
        TextButton plague=new TextButton("Plague: selected species",skin);on(plague,()->simulation.triggerDisaster(new Plague(simulation,plagueSpecies.getSelected())));
        content.add(plague).growX().height(30).padTop(4).row();
        saves=actions==null ? null : new SaveLoadPanel(skin,actions,Long.toString(simulation.seed()));
        if(saves!=null)content.add(saves).growX().row();
        ScrollPane scroll=new ScrollPane(content,skin);scroll.setFadeScrollBars(false);scroll.setScrollingDisabled(true,false);
        add(scroll).grow();
    }
    private static void on(TextButton button,Runnable action) {
        button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ClickListener(){@Override public void clicked(com.badlogic.gdx.scenes.scene2d.InputEvent event,float x,float y){action.run();}});
    }
    public void refresh(double x,double y) {
        pause.setText(simulation.isPaused()?"Play [SPACE]":"Pause [SPACE]");pause.setChecked(simulation.isPaused());
        speeds.forEach((speed,button)->button.setChecked(simulation.speed()==speed));
        modes.forEach((mode,button)->button.setChecked(tools.tool()==mode));message.setText(tools.message());
        weather.setText("Here: "+simulation.weatherAt(x,y)+(simulation.forcedWeather().isPresent() ? " (forced)" : " (regional)"));
        if(saves!=null)saves.refresh();
    }
}
