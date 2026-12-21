package com.littlevoicelabs;

/**
 * One word of an {@link ExplainResult}, fillers included.
 *
 * @param word            the word as heard
 * @param start           start time in seconds, or null
 * @param end             end time in seconds, or null
 * @param confidence      the word model's confidence, 0 to 1, or null when unavailable
 * @param filler          whether the word is a filler (um, uh, ...; "like" with countLikeAsFiller)
 * @param fillerBefore    whether an unwritten filler was probably just before this word (inferred)
 * @param timingEstimated whether no sounds were matched to this word, so its times are spaced evenly
 */
public record ExplainWord(
        String word,
        Double start,
        Double end,
        Double confidence,
        boolean filler,
        boolean fillerBefore,
        boolean timingEstimated) {}
