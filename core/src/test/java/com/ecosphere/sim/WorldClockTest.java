package com.ecosphere.sim;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/** Demonstrates tests of Singleton identity and simulation-time day/night projection. */
class WorldClockTest {
    @Test
    void singletonTracksTimeAndWrapsDayFraction() {
        WorldClock clock = WorldClock.getInstance();
        assertSame(clock, WorldClock.getInstance());
        clock.setTime(0);
        assertTrue(clock.isDay());
        clock.setTime(90);
        assertEquals(0.75, clock.dayFraction());
        assertFalse(clock.isDay());
        clock.setTime(150);
        assertEquals(150, clock.time());
        assertEquals(2,clock.dayCount());
        assertEquals(0.25, clock.dayFraction());
        assertThrows(IllegalArgumentException.class, () -> clock.setTime(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> clock.setTime(-1));
        clock.setTime(0);
    }
}
