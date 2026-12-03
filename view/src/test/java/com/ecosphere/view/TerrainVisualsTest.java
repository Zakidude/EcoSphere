package com.ecosphere.view;
import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.Input;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.world.Biome;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Demonstrates worker-safe terrain generation and independent presentation settings without a GL context. */
class TerrainVisualsTest {
    @Test void subTileGuttersMatchBothNeighborAxesExactlyAndPaintingIsSeeded() {
        var settings=new VisualSettings();var terrain=new TerrainGenerator(42);var painter=new TerrainPainter(terrain,42,settings);
        TerrainPainter.Raster a=painter.paint(0,0,VisualSettings.Quality.HIGH),right=painter.paint(1,0,VisualSettings.Quality.HIGH),above=painter.paint(0,1,VisualSettings.Quality.HIGH);
        int width=a.width();assertEquals(130,width);
        for(int i=0;i<width;i++) {
            assertEquals(a.rgba()[i*width+width-2],right.rgba()[i*width]);
            assertEquals(a.rgba()[i*width+width-1],right.rgba()[i*width+1]);
            assertEquals(a.rgba()[i],above.rgba()[(width-2)*width+i]);
            assertEquals(a.rgba()[width+i],above.rgba()[(width-1)*width+i]);
        }
        assertArrayEquals(a.rgba(),painter.paint(0,0,VisualSettings.Quality.HIGH).rgba());
        assertFalse(Arrays.equals(a.rgba(),new TerrainPainter(terrain,7,settings).paint(0,0,VisualSettings.Quality.HIGH).rgba()));
    }
    @Test void bordersContainMixedColorsDepthIsVisibleAndDetailHasNoConstantDiagonalHash() {
        var settings=new VisualSettings();
        var split=new TerrainGenerator((x,y)->0,(x,y)->y/16-1,(x,y)->0,(e,m,t)->m<.5 ? Biome.DESERT : Biome.FOREST);
        var raster=new TerrainPainter(split,42,settings).paint(0,0,VisualSettings.Quality.HIGH);
        int index=(raster.width()-1-(16*4+1))*raster.width()+33;
        int red=(raster.rgba()[index]>>>24)&255;assertTrue(red>50 && red<200,"Expected blended border, red="+red);
        for(int row=50;row<80;row++) {
            int one=(raster.rgba()[row*raster.width()+33]>>>24)&255,next=(raster.rgba()[(row+1)*raster.width()+33]>>>24)&255;
            assertTrue(Math.abs(one-next)<50,"Hard biome edge remained");
        }
        var water=new TerrainGenerator((x,y)->x/32-1,(x,y)->0,(x,y)->0,(e,m,t)->Biome.OCEAN);
        var sea=new TerrainPainter(water,42,settings).paint(0,0,VisualSettings.Quality.HIGH);
        int deep=(sea.rgba()[65*130+3]>>>16)&255,shallow=(sea.rgba()[65*130+98]>>>16)&255;
        assertTrue(shallow>deep);
        Set<Double> diagonal=new HashSet<>();for(int i=0;i<32;i++)diagonal.add(DecorationGenerator.noise(i,31-i,42));
        assertEquals(32,diagonal.size());
    }
    @Test void propsAreDeterministicBiomeSpecificAndWithinTheirOwnedChunk() {
        var settings=new VisualSettings();Biome[] biomes={Biome.FOREST,Biome.DESERT,Biome.MOUNTAIN,Biome.GRASSLAND,Biome.TUNDRA};
        DecorationGenerator.Kind[] kinds=DecorationGenerator.Kind.values();
        for(int i=0;i<biomes.length;i++) {
            Biome biome=biomes[i];var terrain=new TerrainGenerator((x,y)->0,(x,y)->0,(x,y)->0,(e,m,t)->biome);
            var generator=new DecorationGenerator(terrain,42,settings);var first=generator.generate(1,2);
            assertFalse(first.isEmpty());assertEquals(first,generator.generate(1,2));
            assertThrows(UnsupportedOperationException.class,first::clear);
            for(var prop:first) { assertEquals(kinds[i],prop.kind());assertTrue(prop.x()>=32 && prop.x()<64 && prop.y()>=64 && prop.y()<96); }
        }
    }
    @Test void lightingIsCyclicKeepsAnimalsReadableAndHotkeysAreViewOnly() {
        var settings=new VisualSettings();var lighting=new DayNightLighting(settings);
        assertEquals(lighting.at(0),lighting.at(1));
        var night=lighting.at(.75);assertTrue(night.blue()>night.red());assertTrue(night.entityRed()>.7);assertTrue(night.entityRed()>night.red());
        assertTrue(lighting.at(0).shadowX()<0);assertTrue(lighting.at(.48).shadowX()>0);
        assertTrue(settings.keyDown(Input.Keys.N));assertEquals(1,lighting.at(.75).red());
        assertTrue(settings.keyDown(Input.Keys.F3));assertEquals(VisualSettings.Quality.LOW,settings.quality());
        assertEquals(2,settings.pixelsPerTile(settings.quality()));assertEquals(0,settings.shimmerStrength());
        assertFalse(settings.keyDown(Input.Keys.A));
    }
}

