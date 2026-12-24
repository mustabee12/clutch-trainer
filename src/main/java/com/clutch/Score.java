package com.clutch;

import java.util.HashMap;
import java.util.Map;

/** Statistics and scoring. No Minecraft imports, so it can be tested on its own. */
public class Score {
    public int attempts, successes, failures, streak, bestStreak, longestFall, reactions;
    public long points, bestReactionMs, totalReactionMs;
    public Map<String, Integer> byType = new HashMap<>();

    public int success(String id, long reactionMs, int fall, boolean perfect, double multiplier) {
        attempts++;
        successes++;
        streak++;
        bestStreak = Math.max(bestStreak, streak);
        longestFall = Math.max(longestFall, fall);
        byType.merge(id, 1, Integer::sum);
        if (reactionMs >= 0) {
            reactions++;
            totalReactionMs += reactionMs;
            if (bestReactionMs == 0 || reactionMs < bestReactionMs) bestReactionMs = reactionMs;
        }
        double combo = 1 + Math.min(streak - 1, 10) * 0.1;
        int gained = (int) Math.round((perfect ? 200 : 100) * multiplier * combo);
        points += gained;
        return gained;
    }

    public void failure() {
        attempts++;
        failures++;
        streak = 0;
    }

    public String summary() {
        String best = byType.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("-");
        return "Attempts " + attempts + " | Won " + successes + " | Lost " + failures
                + " | " + (attempts == 0 ? 0 : successes * 100 / attempts) + "%"
                + "\nBest reaction " + bestReactionMs + " ms | Average " + (reactions == 0 ? 0 : totalReactionMs / reactions) + " ms"
                + "\nLongest fall " + longestFall + " | Best type " + best
                + "\nStreak " + streak + " | Highest " + bestStreak + " | Score " + points;
    }
}
