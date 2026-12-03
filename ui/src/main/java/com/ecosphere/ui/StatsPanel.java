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
        this.simulation=simulation;GeneratedSkin.panel(this,skin,"WORLD STATISTICS");text=new Label("",skin);add(text).growX().left();
    }
    public void refresh() {
        var tracker=simulation.populationTracker();
        StringBuilder value=new StringBuilder(String.format(Locale.ROOT,"Time: %.1f s  |  Day %d\nEntities: %d\nBirths: %d (includes initial)\n",simulation.time(),WorldClock.getInstance().dayCount(),simulation.entities().size(),tracker.births()));
        for(var cause:DeathCause.values())value.append(cause).append(": ").append(tracker.deaths().get(cause)).append('\n');
        for(var type:SpeciesType.values())value.append(type).append(": ").append(simulation.counts().get(type)).append('\n');
        text.setText(value);
    }
}
