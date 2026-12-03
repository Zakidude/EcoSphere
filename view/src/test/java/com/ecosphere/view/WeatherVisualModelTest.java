package com.ecosphere.view;

import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.sim.*;
import com.ecosphere.sim.disaster.Wildfire;
import com.ecosphere.world.*;
import com.badlogic.gdx.Input;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Tests read-only weather projection, temporal fades, bounded emitters and quality budgets without GL. */
class WeatherVisualModelTest {
    private Simulation flat() {
        var terrain=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->Biome.GRASSLAND);
        return new Simulation(terrain,new ChunkManager(terrain),new Random(42));
    }
    @Test void precipitationAndTintWeightsFadeContinuouslyWithoutAdvancingSimulation() {
        var sim=flat();var settings=new VisualSettings();var model=new WeatherVisualModel(sim,settings);
        sim.forceWeather(WeatherType.RAIN);model.update(2048,2048,320,180,.1f);
        float first=model.average(WeatherType.RAIN);assertTrue(first>0 && first<1);
        model.update(2048,2048,320,180,2);assertTrue(model.average(WeatherType.RAIN)>.99);
        sim.forceWeather(WeatherType.SNOW);model.update(2048,2048,320,180,.1f);
        assertTrue(model.average(WeatherType.SNOW)>0);assertTrue(model.average(WeatherType.RAIN)>0);
        model.update(2048,2048,320,180,3);assertTrue(model.average(WeatherType.SNOW)>.99);assertTrue(model.average(WeatherType.RAIN)<.01);
        assertEquals(0,sim.time());assertEquals(0,sim.stepCount());assertEquals(0,sim.entities().size());
        assertThrows(IllegalArgumentException.class,()->model.update(0,0,1,1,-1));
    }
    @Test void firesAreCulledCappedAndFadeAfterCommandCompletes() {
        var sim=flat();var settings=new VisualSettings();var model=new WeatherVisualModel(sim,settings);
        sim.triggerDisaster(new Wildfire(sim,2048,2048,.5));sim.triggerDisaster(new Wildfire(sim,100,100,.5));
        model.update(2048,2048,320,180,.1f);assertEquals(1,model.fires().size());
        assertTrue(model.fires().getFirst().strength()>0);sim.advance(.5);
        model.update(2048,2048,320,180,.1f);assertEquals(1,model.fires().size());
        model.update(2048,2048,320,180,4);assertTrue(model.fires().isEmpty());
        for(int i=0;i<30;i++)sim.triggerDisaster(new Wildfire(sim,2048+i,2048));
        model.update(2048,2048,320,180,1);assertEquals(settings.maxVisualFires(),model.fires().size());
        assertThrows(UnsupportedOperationException.class,()->model.fires().clear());
        assertEquals(640,settings.weatherParticleLimit());settings.keyDown(Input.Keys.F3);assertEquals(240,settings.weatherParticleLimit());
        assertTrue(settings.fireParticleBudget()<settings.weatherParticleLimit());
    }
    @Test void regionalTintInterpolatesContinuouslyAcrossCellEdges() {
        var terrain=new TerrainGenerator((x,y)->x<2048 ? -.1 : .1,(x,y)->0,(x,y)->0,
                (e,m,t)->e<.5 ? Biome.FOREST : Biome.GRASSLAND);
        var sim=new Simulation(terrain,new ChunkManager(terrain),new Random(42));sim.forceWeather(WeatherType.CLEAR);
        sim.triggerDisaster(new com.ecosphere.sim.disaster.Drought(sim));
        var model=new WeatherVisualModel(sim,new VisualSettings());model.update(2048,2048,320,180,4);
        float left=model.weightAt(.49f,.5f,WeatherType.DROUGHT),middle=model.weightAt(.5f,.5f,WeatherType.DROUGHT),right=model.weightAt(.51f,.5f,WeatherType.DROUGHT);
        assertTrue(left<middle && middle<right);assertEquals((left+right)/2,middle,1e-5);
        assertTrue(right-left<.3);assertEquals(0,model.weightAt(0,.5f,WeatherType.DROUGHT));
        assertTrue(model.weightAt(1,.5f,WeatherType.DROUGHT)>.99);
    }
}
