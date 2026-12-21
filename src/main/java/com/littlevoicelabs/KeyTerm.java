package com.littlevoicelabs;

import java.util.List;

/**
 * Whether and when a requested key term was said.
 *
 * @param term  the term as requested
 * @param said  whether it was said at least once
 * @param count how many times it was said
 * @param times when each saying started, in seconds; an element is null when its time is unknown (never null)
 */
public record KeyTerm(String term, boolean said, int count, List<Double> times) {
    /** Normalises an absent list to an empty one. */
    public KeyTerm {
        times = Nulls.list(times);
    }
}
