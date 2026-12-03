package com.ecosphere.view;

import com.badlogic.gdx.Input;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Tests presentation-only itinerary, toggling and time partitioning without a graphics context. */
class DemoTourTest {
    @Test void tourStartsStoppedTogglesAndLoopsAtItsStartingWaypoint() {
        var tour=new DemoTour();assertFalse(tour.active());assertFalse(tour.keyDown(Input.Keys.G));
        assertTrue(tour.keyDown(Input.Keys.C));assertTrue(tour.active());
        assertEquals(1888,tour.update(7).y(),.001);
        assertEquals(tour.start(),tour.update(49));tour.keyDown(Input.Keys.C);assertFalse(tour.active());
        assertThrows(IllegalArgumentException.class,()->tour.update(Float.NaN));
    }
    @Test void elapsedTimeRatherThanFrameCountDeterminesCameraPosition() {
        var a=new DemoTour();var b=new DemoTour();a.keyDown(Input.Keys.C);b.keyDown(Input.Keys.C);
        var expected=a.update(1);for(int i=0;i<60;i++)b.update(1f/60);
        var actual=b.update(0);assertEquals(expected.x(),actual.x(),.001);assertEquals(expected.y(),actual.y(),.001);
        b.stop();assertFalse(b.active());assertEquals(b.start(),b.update(0));
    }
}
