package com.ecosphere.sim;

import com.ecosphere.behavior.Steering;
import com.ecosphere.entity.*;
import com.ecosphere.event.SimEvent;
import com.ecosphere.species.SpeciesType;
import com.ecosphere.sim.disaster.Disaster;
import java.util.*;

/** Demonstrates the Memento pattern: immutable, explicit simulation data without terrain, callbacks or rendering. */
public record SaveData(int version,String savedAt,long seed,long ticks,double simTime,double clockTime,
        double accumulator,double speed,boolean paused,double eventTime,String randomState,String disasterRandomState,
        long nextEntityId,List<Long> usedIds,List<EntityData> entities,WeatherData weather,
        List<DisasterData> disasters,PopulationData population,LodData lod,SocialData social,EcologyData ecology) {
    private static final int CURRENT_VERSION=6;
    public static int currentVersion() { return CURRENT_VERSION; }
    public SaveData {
        usedIds=List.copyOf(usedIds);entities=List.copyOf(entities);disasters=List.copyOf(disasters);
        Objects.requireNonNull(savedAt);Objects.requireNonNull(weather);Objects.requireNonNull(population);
        Objects.requireNonNull(randomState);Objects.requireNonNull(disasterRandomState);
    }
    /** Immutable carcass Memento in a separate ID namespace from living populations. */
    public record CarcassData(long id,SpeciesType species,double x,double y,double size,double energy,double remaining) { }
    /** Immutable temporary soil enrichment. */
    public record NutrientData(double x,double y,double remaining) { }
    /** Immutable ecological aggregate; season derives exactly from the saved clock. */
    public record EcologyData(long nextId,List<CarcassData> bodies,List<NutrientData> nutrients) {
        public EcologyData { bodies=List.copyOf(bodies);nutrients=List.copyOf(nutrients); }
    }
    /** Immutable deterministic reduced-rate schedule configuration. */
    public record LodData(boolean enabled,double x,double y,double radius) { }
    /** Immutable lifecycle memento. Lineage is not tracked by this simulation. */
    public record EntityData(SpeciesType species,long id,double x,double y,double previousX,double previousY,
            double age,double energy,boolean baby,double reproductionCooldown,boolean alive,DeathCause deathCause,
            WeatherType weather,AnimalData animal,long parentId,int childCount) { }
    /** Immutable animal action, steering, strategy and independent random-stream memento. */
    public record AnimalData(AnimalState state,double actionRemaining,long foodTargetId,Steering steering,
            String randomState,BehaviorData behavior,AvoidanceData avoidance,NeedData needs) { }
    /** Immutable physiological needs and current shared-water-index destination. */
    public record NeedData(double thirst,double dehydrationSeconds,boolean hasWaterTarget,double waterX,double waterY,double waterRetry) { }
    /** Immutable aggregate membership; runtime references are rebuilt from IDs in two passes. */
    public record GroupData(long id,com.ecosphere.species.SpeciesConfig.SocialKind kind,long leaderId,List<Long> members) {
        public GroupData { members=List.copyOf(members); }
    }
    /** Immutable next identity and stable aggregate order are both causal state. */
    public record SocialData(long nextId,List<GroupData> groups) {
        public SocialData { groups=List.copyOf(groups); }
    }
    /** Immutable navigation memory preserves deterministic continuation around obstacles. */
    public record AvoidanceData(boolean initialized,double anchorX,double anchorY,double window,long goalId,double goalBest,double goalWait,double escapeX,double escapeY,double escapeTime,long ignoredId,double ignoreTime) { }
    /** Immutable recursive Strategy memento; stateless strategies have empty children and no random stream. */
    public record BehaviorData(String type,double heading,double turn,double remaining,boolean paused,
            String randomState,List<BehaviorData> children) {
        public BehaviorData { Objects.requireNonNull(type);children=List.copyOf(children); }
        public static BehaviorData simple(String type) { return new BehaviorData(type,0,0,0,false,null,List.of()); }
    }
    /** Immutable regional State memento; regions derive from seed/time rather than loaded terrain. */
    public record WeatherData(long seed,double time,WeatherType forced) { }
    /** Immutable active Command memento. Instant commands are already represented in population/event history. */
    public record DisasterData(Disaster.Kind kind,double duration,double elapsed,double x,double y) { }
    /** Immutable Observer memento including the next sample deadline and all historical counters. */
    public record PopulationData(double interval,double nextSample,Map<SpeciesType,Long> counts,
            Map<DeathCause,Long> deaths,List<PopulationTracker.Sample> history,List<SimEvent> disasterStarts,
            long births,long meals) {
        public PopulationData {
            counts=Map.copyOf(counts);deaths=Map.copyOf(deaths);history=List.copyOf(history);disasterStarts=List.copyOf(disasterStarts);
        }
    }
}
