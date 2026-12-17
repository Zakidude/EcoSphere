package com.ecosphere.view;
import com.ecosphere.entity.AnimalState;
/** Demonstrates encapsulation of view-only animation defaults independently of simulation state transitions. */
public record AnimationDefinition(String atlasName, int frameCount, float frameDuration, boolean looping) {
    public AnimationDefinition {
        if(atlasName==null || atlasName.isBlank() || frameCount<1 || !Float.isFinite(frameDuration) || frameDuration<=0) {
            throw new IllegalArgumentException("Invalid animation definition");
        }
    }
    public static AnimationDefinition forState(AnimalState state) {
        return switch(state) {
            case WANDERING -> new AnimationDefinition("walk",4,.18f,true);
            case FLEEING, HUNTING -> new AnimationDefinition("run",4,.10f,true);
            case EATING -> new AnimationDefinition("eat",3,.20f,true);
            case RESTING -> new AnimationDefinition("idle",2,.45f,true);
            case DRINKING -> new AnimationDefinition("drink",3,.2f,true);
            case SLEEPING -> new AnimationDefinition("sleep",3,.6f,true);
            case DEAD -> new AnimationDefinition("death",3,.18f,false);
        };
    }
}
