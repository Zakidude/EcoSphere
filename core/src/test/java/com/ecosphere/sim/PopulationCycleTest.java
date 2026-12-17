package com.ecosphere.sim;
import static org.junit.jupiter.api.Assertions.*;
import com.ecosphere.gen.TerrainGenerator;
import com.ecosphere.species.*;
import com.ecosphere.world.ChunkManager;
import com.ecosphere.event.SimEvent;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Demonstrates deterministic Observer history verification and twenty-minute ecological balance and latency regressions. */
class PopulationCycleTest {
    private Simulation simulation(long seed) {
        var terrain=new TerrainGenerator(seed);
        var sim=new Simulation(terrain,new ChunkManager(terrain),new Random(seed));
        sim.populate(); return sim;
    }
    @ParameterizedTest(name="twenty minutes, seed {0}")
    @ValueSource(longs={42,7})
    void twentyMinutesSurviveWithoutSaturatingCapsAndStayWithinTickBudgets(long seed) throws Exception {
        long setup=System.nanoTime();Simulation sim=simulation(seed);double startup=(System.nanoTime()-setup)/1e6;
        sim.events().subscribe(event->{
            if(event.type()==SimEvent.Type.BORN) {
                var child=sim.entities().getLast();assertEquals(event.entityId(),child.id());assertTrue(child.isBaby());
                assertTrue(child.config().acceptsHabitat(sim.terrain(),child.x(),child.y()));
            }
        });
        var types=SpeciesType.values();int[] caps=java.util.Arrays.stream(types).mapToInt(t->SpeciesConfig.forType(t).hardCap()).toArray();long[] atCap=new long[types.length],streak=new long[types.length],longest=new long[types.length];
        StringBuilder report=new StringBuilder("## Seed "+seed+"\n\nMinute | Season | Animals | Plants");
        for(var type:types)report.append(" | ").append(type);
        report.append(" | Carcasses | Avg tick ms | Max tick ms\n--- | --- | --- | ---");
        for(var type:types)report.append(" | ---");report.append(" | --- | --- | ---\n");
        StringBuilder biomes=new StringBuilder("### Seed "+seed+": population by occupied biome\n\nMinute | Biome");
        for(var type:types)biomes.append(" | ").append(type);biomes.append("\n--- | ---");for(var type:types)biomes.append(" | ---");biomes.append('\n');
        var threadTimes=java.lang.management.ManagementFactory.getThreadMXBean();
        long elapsed=0,worst=0,worstCpu=0;double worstTime=0;long minAnimals=Long.MAX_VALUE,maxAnimals=0;var seen=EnumSet.noneOf(Season.class);
        for(int minute=0;minute<=20;minute++) {
            if(minute>0)for(int tick=0;tick<1200;tick++) {
                long cpuBegin=threadTimes.getCurrentThreadCpuTime(),begin=System.nanoTime();sim.advance(.05);long duration=System.nanoTime()-begin,cpuDuration=threadTimes.getCurrentThreadCpuTime()-cpuBegin;
                elapsed+=duration;if(duration>worst){worst=duration;worstTime=sim.time();worstCpu=cpuDuration;}
                if(duration>40_000_000)System.err.printf(Locale.ROOT,"Slow tick seed=%d time=%.2f ms=%.3f cpuMs=%.3f entities=%d carcasses=%d%n",seed,sim.time(),duration/1e6,cpuDuration/1e6,sim.entities().size(),sim.carcasses().size());
                long animalsNow=0;for(var type:types) {
                    int index=type.ordinal();long count=sim.counts().get(type);if(type.isAnimal())animalsNow+=count;
                    if(count<=0)fail("Extinction of "+type+" on seed "+seed+" at "+sim.time());
                    if(count>caps[index])fail("Exceeded cap of "+type);
                    if(count==caps[index]){atCap[index]++;longest[index]=Math.max(longest[index],++streak[index]);}else streak[index]=0;
                }
                minAnimals=Math.min(minAnimals,animalsNow);maxAnimals=Math.max(maxAnimals,animalsNow);
                if(animalsNow<1500||animalsNow>2500)fail("Animal budget range on seed "+seed+" at "+sim.time()+": "+animalsNow);
                if(sim.carcasses().size()>SeasonEffects.carcassCap())fail("Carcass cap exceeded");
            }
            long animals=sim.counts().entrySet().stream().filter(e->e.getKey().isAnimal()).mapToLong(Map.Entry::getValue).sum();
            assertTrue(animals>=1500&&animals<=2500,"Seed "+seed+" minute "+minute+" animals="+animals);
            seen.add(sim.season());report.append(minute).append(" | ").append(sim.season()).append(" | ").append(animals).append(" | ").append(sim.entities().size()-animals);
            for(var type:types)report.append(" | ").append(sim.counts().get(type));
            report.append(" | ").append(sim.carcasses().size()).append(String.format(Locale.ROOT," | %.3f | %.3f%n",minute==0?0:elapsed/1e6/(minute*1200),worst/1e6));
            if(minute%5==0) {
                var sample=BiomePopulationReport.sample(sim);long sum=0;
                for(var biome:com.ecosphere.world.Biome.values()) {
                    biomes.append(minute).append(" | ").append(biome);
                    for(var type:types){long count=sample.counts().get(biome).get(type);sum+=count;biomes.append(" | ").append(count);}biomes.append('\n');
                }
                assertEquals(sim.entities().size(),sum);
            }
            var directory=java.nio.file.Path.of("build/reports");java.nio.file.Files.createDirectories(directory);
            java.nio.file.Files.writeString(directory.resolve("population-12f-"+seed+"-progress.md"),report.toString());
        }
        assertEquals(EnumSet.allOf(Season.class),seen);assertEquals(121,sim.populationTracker().history().size());
        report.append(String.format(Locale.ROOT,"\nInitialization (outside fixed ticks): %.1f ms. 24,000 measured ticks; average %.3f ms, maximum %.3f ms.\n",startup,elapsed/1e6/24000,worst/1e6));
        report.append(String.format(Locale.ROOT,"Worst tick at sim time %.2fs. Animal range across all ticks: %d–%d.\n",worstTime,minAnimals,maxAnimals));
        report.append(String.format(Locale.ROOT,"Thread CPU time of the worst wall-clock tick: %.3f ms (OS accounting granularity applies).\n",worstCpu/1e6));
        report.append("\nSpecies | Cap | Sim seconds at cap | Longest consecutive seconds\n--- | --- | --- | ---\n");
        for(var type:types){int i=type.ordinal();report.append(type).append(" | ").append(SpeciesConfig.forType(type).hardCap()).append(" | ").append(atCap[i]*.05).append(" | ").append(longest[i]*.05).append('\n');}
        String complete=report+"\n"+biomes;System.out.println(complete);
        java.nio.file.Files.writeString(java.nio.file.Path.of("build/reports/population-12f-"+seed+".md"),complete);
        for(var type:types){assertTrue(atCap[type.ordinal()]<=2400,"Too much time at cap: "+type);assertTrue(longest[type.ordinal()]<=1200,"Sustained cap: "+type);}
        assertTrue(elapsed/1e6/24000<30,"Average tick exceeds 30ms");assertTrue(worst/1e6<60,"Maximum tick exceeds 60ms: "+worst/1e6);
    }
    @Test void sameSeedProducesIdenticalHistoryAndEvents() {
        Simulation a=simulation(42), b=simulation(42);
        List<SimEvent> first=new ArrayList<>(), second=new ArrayList<>();
        a.events().subscribe(first::add); b.events().subscribe(second::add);
        a.advance(60); b.advance(60);
        assertEquals(a.populationTracker().history(),b.populationTracker().history());
        assertEquals(first,second);
        assertEquals(a.populationTracker().deaths(),b.populationTracker().deaths());
    }
}
