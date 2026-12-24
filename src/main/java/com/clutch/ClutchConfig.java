package com.clutch;

import java.util.HashSet;
import java.util.Set;

public class ClutchConfig {
    public int minSeconds = 10, maxSeconds = 15;
    /** 0 means the height comes from the challenge and difficulty. */
    public int customHeight = 0;
    public Difficulty difficulty = Difficulty.NORMAL;
    public boolean randomDifficulty = false, randomHeight = true, randomSurface = true,
            randomStart = true, randomObstacles = true;
    public Set<String> disabled = new HashSet<>();
}
