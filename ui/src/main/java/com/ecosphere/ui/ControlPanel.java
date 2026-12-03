package com.ecosphere.ui;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.ecosphere.sim.Simulation;
import com.ecosphere.species.SpeciesType;
import java.util.*;
/** Demonstrates composition of Scene2D controls with guarded simulation and map-tool commands. */
public final class ControlPanel extends Table {
    private final Simulation simulation;
    private final WorldInteractionController tools;
    private final TextButton pause;
    private final Map<Double,TextButton> speeds=new LinkedHashMap<>();
    private final Map<WorldInteractionController.Tool,TextButton> modes=new EnumMap<>(WorldInteractionController.Tool.class);
    private final Label message;
    public ControlPanel(Skin skin,Simulation simulation,WorldInteractionController tools) {
        this.simulation=simulation;this.tools=tools;GeneratedSkin.panel(this,skin,"CONTROLS [TAB]");
        pause=new TextButton("Pause [SPACE]",skin);add(pause).growX().height(30).row();on(pause,simulation::togglePause);
        Table speedRow=new Table();
        for(double speed:new double[]{.5,1,2,4,8}) {
            TextButton button=new TextButton(speed==.5 ? "0.5x" : (int)speed+"x",skin);speeds.put(speed,button);
            speedRow.add(button).growX().height(29).padRight(3);on(button,()->simulation.setSpeed(speed));
        }
        add(speedRow).growX().padTop(6).row();
        SelectBox<SpeciesType> species=new SelectBox<>(skin);species.setItems(SpeciesType.values());species.setSelected(tools.spawnSpecies());
        add(species).growX().height(30).padTop(10).row();
        species.addListener(new ChangeListener(){@Override public void changed(ChangeEvent event,Actor actor){tools.setSpawnSpecies(species.getSelected());tools.setTool(WorldInteractionController.Tool.SPAWN);}});
        Table modeRow=new Table();
        for(var mode:WorldInteractionController.Tool.values()) {
            TextButton button=new TextButton(mode.name().substring(0,1)+mode.name().substring(1).toLowerCase(Locale.ROOT),skin);
            modes.put(mode,button);modeRow.add(button).growX().height(30).padRight(3);on(button,()->tools.setTool(mode));
        }
        add(modeRow).growX().padTop(6).row();message=new Label("",skin);message.setWrap(true);
        add(message).growX().height(48).padTop(7).row();
    }
    private static void on(TextButton button,Runnable action) {
        button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ClickListener(){@Override public void clicked(com.badlogic.gdx.scenes.scene2d.InputEvent event,float x,float y){action.run();}});
    }
    public void refresh() {
        pause.setText(simulation.isPaused()?"Play [SPACE]":"Pause [SPACE]");pause.setChecked(simulation.isPaused());
        speeds.forEach((speed,button)->button.setChecked(simulation.speed()==speed));
        modes.forEach((mode,button)->button.setChecked(tools.tool()==mode));message.setText(tools.message());
    }
}
