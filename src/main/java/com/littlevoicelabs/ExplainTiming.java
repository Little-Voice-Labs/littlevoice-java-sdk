package com.littlevoicelabs;

import java.util.List;

/**
 * Speaking time, rate and pauses of an {@link ExplainResult}.
 *
 * @param durationS        audio duration in seconds
 * @param speechS          seconds from the first word to the last, less the pauses, or null
 * @param wordsPerMinute   non-filler words per minute of {@code speechS}, or null
 * @param pauseThresholdMs the shortest silence counted as a pause, in ms
 * @param pauses           the pauses (never null)
 * @param longestPauseS    the longest pause in seconds (0 when there are none)
 */
public record ExplainTiming(
        double durationS,
        Double speechS,
        Double wordsPerMinute,
        int pauseThresholdMs,
        List<Pause> pauses,
        double longestPauseS) {
    /** Normalises an absent list to an empty one. */
    public ExplainTiming {
        pauses = Nulls.list(pauses);
    }
}
