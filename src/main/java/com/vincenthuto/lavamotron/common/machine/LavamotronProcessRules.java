package com.vincenthuto.lavamotron.common.machine;

public final class LavamotronProcessRules {
    public static final int LAVA_PER_CYCLE = 1_000;

    private LavamotronProcessRules() {
    }

    public static boolean canCompleteSolid(
            boolean outputMatches, int outputCount, int resultCount, int outputLimit) {
        return outputMatches
                && resultCount > 0
                && outputCount >= 0
                && outputCount + resultCount <= outputLimit;
    }

    public static boolean canCompleteLiquid(int tankAmount, int tankCapacity) {
        return tankAmount >= 0 && tankCapacity - tankAmount >= LAVA_PER_CYCLE;
    }
}
