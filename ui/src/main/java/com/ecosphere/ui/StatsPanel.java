package com.ecosphere.ui;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.ecosphere.entity.DeathCause;
import com.ecosphere.sim.*;
import com.ecosphere.species.SpeciesType;
import java.util.Locale;
/** Demonstrates read-only projection of population Observer counters into live Scene2D statistics. */
public final class StatsPanel extends Table {
    private final Label text;
    private final Simulation simulation;
    public StatsPanel(Skin skin,Simulation simulation) {
        this.simulation=simulation;GeneratedSkin.panel(this,skin,"WORLD STATISTICS");text=new Label("",skin);text.setWrap(true);ScrollPane scroll=new ScrollPane(text,skin);scroll.setScrollingDisabled(true,false);scroll.setFadeScrollBars(false);add(scroll).grow();
    }
    public void refresh(double x,double y) {
        var tracker=simulation.populationTracker();
        StringBuilder value=new StringBuilder(String.format(Locale.ROOT,"Time: %.1f s  |  Day %d\nEntities: %d\nBirths: %d (includes initial)\n",simulation.time(),WorldClock.getInstance().dayCount(),simulation.entities().size(),tracker.births()));
        value.append("Season: ").append(simulation.season()).append("\nCarcasses: ").append(simulation.carcasses().size()).append("\n");
        value.append("Weather here: ").append(simulation.weatherAt(x,y)).append("\nActive disasters: ").append(simulation.activeDisasters().size()).append("\n");
        for(var disaster:simulation.activeDisasters())value.append(disaster.name()).append("\n");
        for(var cause:DeathCause.values())value.append(cause).append(": ").append(tracker.deaths().get(cause)).append('\n');
        for(var type:SpeciesType.values())value.append(type).append(": ").append(simulation.counts().get(type)).append('\n');
        text.setText(value);
    }
}
