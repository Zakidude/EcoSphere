package com.ecosphere.sim;
import org.junit.jupiter.api.Test;
import java.util.concurrent.TimeUnit;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
/** Tests Producer-Consumer FIFO ownership, immutable publications and joined shutdown. */
class SimulationRunnerTest {
    @Test void lodScheduleIsDeterministicAndSurvivesSaveRestoration() {
        var first=new Simulation(42);first.populate();first.configureLod(true,0,0,100);
        var second=Simulation.restore(first.snapshot("2026-01-01T00:00:00Z"));
        first.advance(4);second.advance(4);
        assertEquals(first.snapshot("2026-01-01T00:00:00Z"),second.snapshot("2026-01-01T00:00:00Z"));
        assertTrue(second.lodEnabled());second.configureLod(false,0,0,100);assertFalse(second.lodEnabled());
    }
    @Test void commandsAreFifoAndShutdownJoinsEvenWithRapidReplacementStyleCycles() throws Exception {
        for(int cycle=0;cycle<8;cycle++) {
            var sim=new Simulation(42);sim.togglePause();var runner=new SimulationRunner(sim);var order=new ArrayList<Integer>();
            runner.submit(s->order.add(1));runner.submit(s->order.add(2));var barrier=runner.submit(s->assertEquals(List.of(1,2),order));runner.start();
            barrier.get(5,TimeUnit.SECONDS);runner.close();assertFalse(runner.isAlive());
            assertThrows(UnsupportedOperationException.class,()->runner.latest().state().entities().clear());
            assertTrue(runner.submit(s->{}).isCompletedExceptionally());
        }
    }
    @Test void fixedCommandedTicksAreIndependentOfConsumerPolling() throws Exception {
        SaveData[] states=new SaveData[2];
        for(int run=0;run<2;run++) {
            var sim=new Simulation(42);sim.populate();sim.togglePause();
            try(var runner=new SimulationRunner(sim)) {
                int index=run;
                var barrier=runner.submit(s->{s.togglePause();for(int i=0;i<40;i++)s.advance(.05);s.togglePause();states[index]=s.snapshot("2026-01-01T00:00:00Z");});
                runner.start();if(run==1)for(int i=0;i<10000;i++)runner.latest();barrier.get(10,TimeUnit.SECONDS);
            }
        }
        assertEquals(states[0],states[1]);
    }
}
