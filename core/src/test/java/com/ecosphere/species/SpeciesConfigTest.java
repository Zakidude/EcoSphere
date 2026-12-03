package com.ecosphere.species;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
/** Demonstrates immutable balance configuration and per-species rule validation. */
class SpeciesConfigTest {
    @Test void allSpeciesHaveFiniteRulesImmutableSetsAndPopulationLimits() {
        for(var type:SpeciesType.values()) {
            var c=SpeciesConfig.forType(type);
            assertTrue(c.hardCap()>=c.initialCount()); assertTrue(c.cooldown()>0); assertTrue(c.maturityAge()>0);
            assertTrue(c.reproductionCost()<c.maxEnergy()*c.reproductionThreshold());
            assertThrows(UnsupportedOperationException.class,()->c.habitat().clear());
            assertThrows(UnsupportedOperationException.class,()->c.preyTypes().clear());
        }
        var c=SpeciesConfig.forType(SpeciesType.GRASS);
        assertThrows(IllegalArgumentException.class,()->new SpeciesConfig(-1,c.maxAge(),c.maxEnergy(),0,c.growth(),c.size(),c.color(),c.habitat(),0,c.preyTypes(),c.maturityAge(),c.reproductionThreshold(),c.reproductionCost(),c.cooldown(),c.reproductionChance(),c.spawnRadius(),c.densityRadius(),c.densityCap(),c.hardCap(),0,0,0,c.initialCount()));
    }
}
