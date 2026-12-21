package com.littlevoicelabs;

import java.util.List;
import java.util.Map;

/**
 * One word of a {@link ScoreResult}.
 *
 * @param word         the word
 * @param expected     the expected IPA
 * @param heard        the IPA heard
 * @param correct      whether the word counts as correct
 * @param start        start time in seconds, or null
 * @param end          end time in seconds, or null
 * @param errors       the sound errors in the word (never null)
 * @param matchCorrect gop mode only: the match-mode verdict, or null
 * @param score        gop mode only: 0-100 score, or null
 * @param soundedLike  gop mode only: what each sound sounded like (empty when absent)
 * @param phoneScores  gop mode only: per-sound scores (empty when absent)
 */
public record ScoredWord(
        String word,
        String expected,
        String heard,
        boolean correct,
        Double start,
        Double end,
        List<PhoneError> errors,
        Boolean matchCorrect,
        Integer score,
        Map<String, String> soundedLike,
        List<PhoneScore> phoneScores) {
    /** Normalises absent collections to empty ones. */
    public ScoredWord {
        errors = Nulls.list(errors);
        soundedLike = Nulls.map(soundedLike);
        phoneScores = Nulls.list(phoneScores);
    }
}
