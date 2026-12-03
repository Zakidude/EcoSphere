package com.ecosphere.event;
import com.ecosphere.entity.DeathCause;
import com.ecosphere.species.SpeciesType;
import java.util.Objects;
/** Demonstrates immutable event data for Observer notifications. otherId identifies food on ATE events. */
public record SimEvent(Type type, double time, long entityId, SpeciesType species, DeathCause cause, long otherId) {
    /** Demonstrates a closed event vocabulary. */
    public enum Type { BORN, DIED, ATE }
    public SimEvent {
        Objects.requireNonNull(type); Objects.requireNonNull(species);
        if (!Double.isFinite(time) || time<0 || entityId<=0 || (type==Type.DIED)!=(cause!=null)) {
            throw new IllegalArgumentException("Invalid event");
        }
    }
}
