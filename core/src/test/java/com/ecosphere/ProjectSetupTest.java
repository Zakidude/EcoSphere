package com.ecosphere;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Demonstrates encapsulation through a package-private test of the seeded random setup.
 */
class ProjectSetupTest {
    @Test
    void sameSeedProducesSameSequence() {
        Random first = new Random(42L);
        Random second = new Random(42L);
        for (int i = 0; i < 100; i++) {
            assertEquals(first.nextLong(), second.nextLong());
        }
    }
}
