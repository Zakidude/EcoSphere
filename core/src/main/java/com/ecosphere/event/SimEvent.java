package com.ecosphere.event;
import com.ecosphere.entity.DeathCause;
import com.ecosphere.species.SpeciesType;
import java.util.Objects;
/** Demonstrates immutable event data for Observer notifications. otherId identifies food on ATE events. */
public record SimEvent(Type type, double time, long entityId, SpeciesType species, DeathCause cause, long otherId,
        String disasterName) {
    /** Demonstrates a closed event vocabulary. */
    public enum Type { BORN, DIED, ATE, DISASTER_STARTED, DISASTER_ENDED }
    public SimEvent(Type type,double time,long entityId,SpeciesType species,DeathCause cause,long otherId) {
        this(type,time,entityId,species,cause,otherId,null);
    }
    public static SimEvent disaster(Type type,double time,String name) {
        if(type!=Type.DISASTER_STARTED && type!=Type.DISASTER_ENDED)throw new IllegalArgumentException("Not a disaster event");
        return new SimEvent(type,time,0,null,null,0,Objects.requireNonNull(name));
    }
    public SimEvent {
        Objects.requireNonNull(type);
        boolean disaster=type==Type.DISASTER_STARTED || type==Type.DISASTER_ENDED;
        if (!Double.isFinite(time) || time<0 || (type==Type.DIED)!=(cause!=null)
                || (disaster ? entityId!=0 || species!=null || otherId!=0 || disasterName==null || disasterName.isBlank()
                : entityId<=0 || species==null || disasterName!=null)) {
            throw new IllegalArgumentException("Invalid event");
        }
    }
}
