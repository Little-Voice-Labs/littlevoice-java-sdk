package com.littlevoicelabs;

import java.util.List;

/**
 * A repeat or restart in an {@link ExplainResult}.
 *
 * @param start start time in seconds, or null
 * @param end   end time in seconds, or null
 * @param type  "repeat" or "restart" (kept as a string so new values never break parsing): see
 *              {@link SelfCorrectionTypes}
 * @param said  the words said
 * @param words the first and last word indexes it covers (never null)
 */
public record SelfCorrection(Double start, Double end, String type, String said, List<Integer> words) {
    /** Normalises an absent list to an empty one. */
    public SelfCorrection {
        words = Nulls.list(words);
    }
}
