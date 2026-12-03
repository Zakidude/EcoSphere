package com.ecosphere.entity;
import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.behavior.*;
import com.ecosphere.event.*;
import com.ecosphere.sim.EntityFactory;
import com.ecosphere.species.*;
import com.ecosphere.world.SpatialGrid;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Demonstrates State transitions, feeding interfaces, seeded catches, and guarded reproduction. */
class PopulationActionsTest {
    @Test void eatingTransfersEnergyOnceAndLocksEatingStateBriefly() {
        Rabbit rabbit=new Rabbit(1,0,0); Grass grass=new Grass(2,.5,0);
        rabbit.consumeEnergy(30); double before=rabbit.energy(), food=grass.energyValue();
        EventBus bus=new EventBus(); List<SimEvent> events=new ArrayList<>(); bus.subscribe(events::add);
        rabbit.pursueFood(grass); rabbit.resolveActions(new SpatialGrid(),bus,0);
        assertEquals(before+food,rabbit.energy(),1e-9);
        assertFalse(grass.isAlive()); assertEquals(DeathCause.EATEN,grass.deathCause());
        assertEquals(AnimalState.EATING,rabbit.getState());
        rabbit.transitionTo(AnimalState.WANDERING); assertEquals(AnimalState.EATING,rabbit.getState());
        rabbit.resolveActions(new SpatialGrid(),bus,0); assertEquals(1,events.size());
        assertEquals(SimEvent.Type.ATE,events.getFirst().type());
        rabbit.update(rabbit.config().eatingDuration()); assertEquals(AnimalState.WANDERING,rabbit.getState());
        assertThrows(IllegalArgumentException.class,()->rabbit.transitionTo(AnimalState.DEAD));
        rabbit.consumeEnergy(rabbit.maxEnergy());
        assertEquals(DeathCause.STARVATION,rabbit.deathCause()); assertEquals(AnimalState.DEAD,rabbit.getState());
        rabbit.die(DeathCause.EATEN); assertEquals(DeathCause.STARVATION,rabbit.deathCause());
    }
    @Test void seekFoodOnlyRunsWhenHungryAndTreeIsNotFood() {
        Rabbit rabbit=new Rabbit(1,0,0); Grass grass=new Grass(2,10,0); Tree tree=new Tree(3,1,0);
        SpatialGrid grid=new SpatialGrid(); grid.insert(rabbit); grid.insert(grass); grid.insert(tree);
        SeekFoodBehavior seek=new SeekFoodBehavior();
        assertNull(seek.decide(rabbit,new Perception(rabbit,grid),.05));
        rabbit.consumeEnergy(30);
        assertTrue(seek.decide(rabbit,new Perception(rabbit,grid),.05).dx()>0);
        assertThrows(IllegalArgumentException.class,()->rabbit.pursueFood(tree));
        tree.beEaten(); assertTrue(tree.isAlive()); assertTrue(tree.edible().isEmpty());
    }
    @Test void reproductionEnforcesMaturityEnergyCostCooldownAndBabyStats() {
        Rabbit parent=new Rabbit(1,100,100); EntityFactory factory=new EntityFactory(); factory.reserveIdsThrough(1);
        parent.configureReproduction(()->factory.create(SpeciesType.RABBIT,101,100));
        assertFalse(parent.canReproduce()); assertThrows(IllegalStateException.class,parent::reproduce);
        parent.update(parent.config().maturityAge()); parent.gainEnergy(parent.maxEnergy());
        assertTrue(parent.canReproduce()); double energy=parent.energy();
        LivingThing child=parent.reproduce();
        assertEquals(energy-parent.config().reproductionCost(),parent.energy(),1e-9);
        assertTrue(child.isBaby()); assertEquals(0,child.age()); assertTrue(child.size()<parent.size());
        Animal baby=(Animal)child; assertTrue(baby.speed()<parent.speed()); assertTrue(child.maxEnergy()<parent.maxEnergy());
        parent.gainEnergy(parent.maxEnergy()); assertFalse(parent.canReproduce());
        parent.update(parent.config().cooldown()); parent.gainEnergy(parent.maxEnergy()); assertTrue(parent.canReproduce());
        baby.update(baby.config().maturityAge()); assertFalse(baby.isBaby()); assertEquals(parent.speed(),baby.speed());
        parent.consumeEnergy(parent.energy()*.9); assertFalse(parent.canReproduce());
    }
    @Test void successfulAndFailedCatchesAreSeededAndFailureCostsEnergyAndRest() {
        List<Boolean> first=hunts(42), second=hunts(42);
        assertEquals(first,second); assertTrue(first.contains(true)); assertTrue(first.contains(false));
    }
    private List<Boolean> hunts(long seed) {
        Wolf wolf=new Wolf(1,0,0); wolf.configureBehavior(new Random(seed));
        List<Boolean> outcomes=new ArrayList<>();
        for(int i=0;i<50;i++) {
            wolf.gainEnergy(wolf.maxEnergy()); wolf.consumeEnergy(wolf.maxEnergy()/2);
            Rabbit target=new Rabbit(100+i,1,0); wolf.pursueFood(target); double before=wolf.energy();
            wolf.resolveActions(new SpatialGrid(),new EventBus(),i*5);
            outcomes.add(!target.isAlive());
            if(target.isAlive()) {
                assertEquals(before-wolf.config().failedHuntCost(),wolf.energy(),1e-9);
                assertEquals(AnimalState.RESTING,wolf.getState());
            } else { assertEquals(DeathCause.EATEN,target.deathCause()); assertTrue(wolf.energy()>before); }
            wolf.update(5);
        }
        return outcomes;
    }
}
