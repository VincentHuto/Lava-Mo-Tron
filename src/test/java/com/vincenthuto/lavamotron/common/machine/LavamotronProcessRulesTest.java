package com.vincenthuto.lavamotron.common.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LavamotronProcessRulesTest {

    @Test
    void solidModeRequiresRoomForTheWholeRecipeResult() {
        assertTrue(LavamotronProcessRules.canCompleteSolid(true, 60, 4, 64));
        assertFalse(LavamotronProcessRules.canCompleteSolid(true, 61, 4, 64));
        assertFalse(LavamotronProcessRules.canCompleteSolid(false, 0, 4, 64));
    }

    @Test
    void liquidModeRequiresAFullBucketOfTankSpace() {
        assertTrue(LavamotronProcessRules.canCompleteLiquid(9_000, 10_000));
        assertFalse(LavamotronProcessRules.canCompleteLiquid(9_001, 10_000));
    }

    @Test
    void emptySolidOutputAcceptsAnyResultWithinItsStackLimit() {
        assertTrue(LavamotronProcessRules.canCompleteSolid(true, 0, 4, 64));
        assertFalse(LavamotronProcessRules.canCompleteSolid(true, 0, 65, 64));
    }
}
