package com.ecosphere.ui;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.ecosphere.entity.*;
import com.ecosphere.sim.Simulation;
import java.util.Locale;
/** Demonstrates encapsulation of live read-only inspection and follow controls. */
public final class InspectorPanel extends Table {
    private final Label details;
    private final Label energyText;
    private final ProgressBar energy;
    private final TextButton follow;
    private final WorldInteractionController tools;
    private final Simulation simulation;
    public InspectorPanel(Skin skin,Simulation simulation,WorldInteractionController tools) {
        this.tools=tools;this.simulation=simulation;GeneratedSkin.panel(this,skin,"INSPECTOR");
        Table content=new Table();content.top().left();
        details=new Label("",skin);details.setWrap(true);content.add(details).growX().left().row();
        energyText=new Label("Energy",skin);energyText.setWrap(true);content.add(energyText).growX().padTop(8).row();
        energy=new ProgressBar(0,1,.001f,false,skin);content.add(energy).growX().height(14).padTop(4).row();
        ScrollPane scroll=new ScrollPane(content,skin);scroll.setScrollingDisabled(true,false);scroll.setFadeScrollBars(false);add(scroll).grow().row();
        follow=new TextButton("Follow selected [F]",skin);add(follow).growX().height(30).padTop(10).row();
        follow.addListener(new ChangeListener(){@Override public void changed(ChangeEvent event,Actor actor){tools.setFollowing(follow.isChecked());}});
    }
    public void refresh() {
        LivingThing entity=tools.selected();follow.setDisabled(entity==null);follow.setChecked(tools.following());
        if(entity==null) { details.setText("Left-click a creature or plant.\n\nEsc / empty ground clears selection.");energyText.setText("Energy: --");energy.setValue(0);return; }
        String state=entity instanceof Animal animal ? animal.getState().name() : "GROWING";
        String hunger=entity instanceof Animal animal ? String.format(Locale.ROOT,"%.0f%%",animal.hunger()*100) : "not applicable";
        var biome=simulation.terrain().tileAt((int)entity.x(),(int)entity.y()).biome();
        details.setText(String.format(Locale.ROOT,"%s  #%d%s\nState: %s\nAge: %.1f / %.0f s\nHunger: %s\nPosition: %.1f, %.1f\nBiome: %s\nParent: %d | Children: %d",entity.species(),entity.id(),entity.isBaby()?" (baby)":"",state,entity.age(),entity.maxAge(),hunger,entity.x(),entity.y(),biome.displayName(),entity.getParentId(),entity.childCount()));
        entity.animal().ifPresent(a->{
            var group=a.herd();String role=group==null?"Lone":group.kind()==com.ecosphere.species.SpeciesConfig.SocialKind.PACK?(group.leader()==a?"Pack leader":"Pack member"):"Herd member";
            details.setText(details.getText()+String.format(Locale.ROOT,"\nThirst: %.0f%%\nHerd: %d | Size: %d\nRole: %s",a.thirst()*100,group==null?0:group.id(),group==null?1:group.members().size(),role));
        });
        energyText.setText(String.format(Locale.ROOT,"Energy: %.1f / %.1f",entity.energy(),entity.maxEnergy()));energy.setValue((float)(entity.energy()/entity.maxEnergy()));
    }
}
