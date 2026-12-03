package com.ecosphere.event;
import java.util.*;
import java.util.function.Consumer;
/** Demonstrates the Observer pattern with ordered synchronous notifications and safe subscription snapshots. */
public final class EventBus {
    private final List<Consumer<SimEvent>> listeners = new ArrayList<>();
    public void subscribe(Consumer<SimEvent> listener) { listeners.add(Objects.requireNonNull(listener)); }
    public void unsubscribe(Consumer<SimEvent> listener) { listeners.remove(listener); }
    public void publish(SimEvent event) {
        Objects.requireNonNull(event);
        for (var listener : List.copyOf(listeners)) { listener.accept(event); }
    }
}
