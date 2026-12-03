package com.ecosphere.sim;

import com.ecosphere.event.SimEvent;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.*;
import java.util.concurrent.locks.LockSupport;

/** Demonstrates Producer-Consumer ownership, FIFO Commands and an atomic immutable Memento handoff. */
public final class SimulationRunner implements AutoCloseable {
    /** Immutable publication; lists and the transitive Memento graph cannot be mutated by consumers. */
    public record Snapshot(long sequence,long publishedNanos,long eventOffset,SaveData state,List<SimEvent> events,double averageMillis,double maximumMillis) {
        public Snapshot { events=List.copyOf(events); }
    }
    private final Simulation simulation;
    private final ConcurrentLinkedQueue<Runnable> commands=new ConcurrentLinkedQueue<>();
    private final AtomicReference<Snapshot> latest=new AtomicReference<>();
    private final List<SimEvent> notifications=new ArrayList<>();
    private final Thread thread;
    private volatile boolean running=true;
    private long sequence,eventOffset;
    private final java.util.concurrent.atomic.AtomicLong acknowledged=new java.util.concurrent.atomic.AtomicLong();
    public void acknowledge(long offset) { acknowledged.accumulateAndGet(offset,Math::max); }
    private double total,max;
    public SimulationRunner(Simulation simulation) {
        this.simulation=Objects.requireNonNull(simulation);simulation.events().subscribe(notifications::add);
        publish();thread=new Thread(this::loop,"EcoSphere-simulation");thread.setDaemon(true);
    }
    public void start() { thread.start(); }
    public Snapshot latest() { return latest.get(); }
    public CompletableFuture<Void> submit(Consumer<Simulation> command) {
        var result=new CompletableFuture<Void>();
        synchronized(commands) {
            if(!running){result.completeExceptionally(new IllegalStateException("Simulation stopped"));return result;}
            commands.add(()->{try{command.accept(simulation);result.complete(null);}catch(Throwable error){simulation.activateClock();result.completeExceptionally(error);}});
        }
        return result;
    }
    /** Barrier/step hook for deterministic headless scheduling independent of rendering. */
    public CompletableFuture<SaveData> runTicks(int count) {
        var result=new CompletableFuture<SaveData>();
        submit(s->{for(int i=0;i<count;i++)s.advance(.05);result.complete(s.snapshot("2026-01-01T00:00:00Z"));});return result;
    }
    private void loop() {
        long deadline=System.nanoTime();
        try {
            while(running) {
                long now=System.nanoTime();if(now<deadline){LockSupport.parkNanos(deadline-now);continue;}
                long begin=System.nanoTime();Runnable command;while((command=commands.poll())!=null)command.run();
                if(!running)break;
                simulation.advance(.05);double elapsed=(System.nanoTime()-begin)/1e6;total+=elapsed;max=Math.max(max,elapsed);sequence++;publish();
                deadline+=50_000_000L;
            }
        } finally {running=false;Runnable command;while((command=commands.poll())!=null)command.run();}
    }
    private void publish() {
        var previous=latest.get();var events=new ArrayList<SimEvent>();
        if(previous!=null){int skip=(int)Math.clamp(acknowledged.get()-previous.eventOffset(),0,previous.events().size());eventOffset=previous.eventOffset()+skip;events.addAll(previous.events().subList(skip,previous.events().size()));}
        events.addAll(notifications);notifications.clear();
        latest.set(new Snapshot(sequence,System.nanoTime(),eventOffset,simulation.presentationSnapshot(),events,sequence==0?0:total/sequence,max));
    }
    public boolean isAlive() { return thread.isAlive(); }
    @Override public void close() {
        synchronized(commands){running=false;}LockSupport.unpark(thread);
        if(Thread.currentThread()==thread)return;
        try {thread.join(10000);}catch(InterruptedException error){Thread.currentThread().interrupt();throw new IllegalStateException("Interrupted joining simulation",error);}
        if(thread.isAlive())throw new IllegalStateException("Simulation did not stop");
    }
}
