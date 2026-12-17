package com.ecosphere.behavior;
import com.ecosphere.entity.Animal;
import com.ecosphere.species.SpeciesConfig.SocialKind;
import java.util.*;
/** Demonstrates data-driven Composite construction; changing the ordered profile changes priority without nested decisions. */
public final class BehaviorProfiles {
    private BehaviorProfiles() { }
    public static BehaviorStrategy create(Animal self,Random random,List<BehaviorKind> order) {
        List<BehaviorStrategy> behaviors=new ArrayList<>();
        for(var kind:order)behaviors.add(switch(kind) {
            case FLEE->new FleeBehavior();case URGENT_DRINK->new DrinkBehavior(true);case FOOD->self.foodBehavior();
            case SCAVENGE->new ScavengeBehavior();
            case DRINK->new DrinkBehavior(false);case SLEEP->new SleepBehavior();
            case SOCIAL->self.needs().social()==SocialKind.PACK?new PackBehavior():new HerdBehavior();
            case MIGRATE->new MigrateBehavior();case WANDER->new WanderBehavior(random);
        });
        return new PriorityBehavior(behaviors);
    }
}
