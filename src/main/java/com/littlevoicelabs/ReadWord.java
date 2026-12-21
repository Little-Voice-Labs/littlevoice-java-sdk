package com.littlevoicelabs;

import java.util.Map;

/**
 * One passage word of a {@link ReadResult}.
 *
 * @param index       index of the word in the passage
 * @param word        the passage word
 * @param result      "correct", "substitution", "omission", "self_correction", "not_reached" or
 *                    "possible_misread" (kept as a string so new values never break parsing): see
 *                    {@link ReadWordResults}
 * @param said        what the reader said instead, or null
 * @param saidIpa     IPA of what was said on a substitution or omission, or null
 * @param expectedIpa expected IPA, or null
 * @param heardIpa    IPA heard, or null
 * @param score       0-100 pronunciation score, or null
 * @param wordModel   the word model's verdict for a possible misread, or null
 * @param soundedLike what each sound sounded like (empty when absent)
 * @param start       start time in seconds, or null
 * @param end         end time in seconds, or null
 */
public record ReadWord(
        int index,
        String word,
        String result,
        String said,
        String saidIpa,
        String expectedIpa,
        String heardIpa,
        Integer score,
        String wordModel,
        Map<String, String> soundedLike,
        Double start,
        Double end) {
    /** Normalises an absent map to an empty one. */
    public ReadWord {
        soundedLike = Nulls.map(soundedLike);
    }
}
