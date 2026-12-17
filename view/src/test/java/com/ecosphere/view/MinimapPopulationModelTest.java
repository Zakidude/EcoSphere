package com.ecosphere.view;
import com.ecosphere.sim.EntityFactory;
import com.ecosphere.species.SpeciesType;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
/** Verifies immutable snapshot-only minimap projection and species-group coverage. */
class MinimapPopulationModelTest {
    @Test void everySpeciesProjectsAndRetainsNoLiveEntityReferences() {
        var factory=new EntityFactory();var entities=Arrays.stream(SpeciesType.values()).map(t->factory.create(t,2048,1024)).toList();
        var model=new MinimapPopulationModel();model.update(entities.stream().map(e->e.presentationSnapshot()).toList());
        assertEquals(11,model.dots().size());assertEquals(3,model.dots().stream().map(MinimapPopulationModel.Dot::group).distinct().count());
        for(var dot:model.dots()){assertEquals(.5,dot.x());assertEquals(.25,dot.y());assertTrue(dot.group().color()>0);}
        entities.getFirst().die();assertEquals(11,model.dots().size());
        assertThrows(UnsupportedOperationException.class,()->model.dots().clear());
        model.update(entities.stream().map(e->e.presentationSnapshot()).toList());assertEquals(10,model.dots().size());
    }
}
