package com.ecosphere.ui;

import com.ecosphere.sim.SaveService;
import java.util.List;

/** Demonstrates an application-command abstraction that keeps Scene2D independent of desktop world ownership. */
public interface WorldActions {
    void save(int slot);
    void load(int slot);
    void newWorld(String seed);
    List<SaveService.SlotInfo> slots();
    default int selectedSlot() { return 1; }
    /** This UI-only randomness never consumes a simulation stream. */
    default String randomSeed() { return Long.toString(java.util.concurrent.ThreadLocalRandom.current().nextLong()); }
}
