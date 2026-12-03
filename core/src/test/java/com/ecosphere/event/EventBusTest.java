package com.ecosphere.event;
import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.entity.DeathCause;
import com.ecosphere.species.SpeciesType;
import com.ecosphere.sim.PopulationTracker;
import java.util.*;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** Demonstrates Observer delivery, safe unsubscription, death statistics, and immutable timed history. */
class EventBusTest {
    @Test void deliversInOrderAndUnsubscribesWithoutMutatingCurrentDelivery() {
        EventBus bus=new EventBus(); List<SimEvent> delivered=new ArrayList<>();
        Consumer<SimEvent> listener=delivered::add; bus.subscribe(listener);
        var born=new SimEvent(SimEvent.Type.BORN,0,1,SpeciesType.RABBIT,null,0);
        bus.publish(born); bus.unsubscribe(listener); bus.publish(born);
        assertEquals(List.of(born),delivered);
        assertThrows(IllegalArgumentException.class,()->new SimEvent(SimEvent.Type.DIED,0,1,SpeciesType.RABBIT,null,0));
        assertThrows(IllegalArgumentException.class,()->new SimEvent(SimEvent.Type.BORN,0,1,SpeciesType.RABBIT,DeathCause.EATEN,0));
    }
    @Test void trackerRecordsSimulationTimeCountsAndCausesWithoutExposingMutableHistory() {
        PopulationTracker tracker=new PopulationTracker(10); EventBus bus=new EventBus(); bus.subscribe(tracker);
        bus.publish(new SimEvent(SimEvent.Type.BORN,0,1,SpeciesType.RABBIT,null,0)); tracker.record(0);
        bus.publish(new SimEvent(SimEvent.Type.ATE,2,1,SpeciesType.RABBIT,null,2));
        bus.publish(new SimEvent(SimEvent.Type.DIED,3,1,SpeciesType.RABBIT,DeathCause.STARVATION,0));
        tracker.record(5); tracker.record(10);
        assertEquals(2,tracker.history().size()); assertEquals(1,tracker.history().getFirst().counts().get(SpeciesType.RABBIT));
        assertEquals(0,tracker.history().getLast().counts().get(SpeciesType.RABBIT));
        assertEquals(1,tracker.births()); assertEquals(1,tracker.meals()); assertEquals(1,tracker.deaths().get(DeathCause.STARVATION));
        assertThrows(UnsupportedOperationException.class,()->tracker.history().clear());
        assertThrows(UnsupportedOperationException.class,()->tracker.history().getFirst().counts().clear());
        assertThrows(IllegalArgumentException.class,()->new PopulationTracker(0));
    }
}
