package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Result of {@code POST /v1/score}: expected vs heard sounds, per-word results and phone error rate.
 * Scores support a teacher's judgment; they are not a diagnosis or placement decision.
 *
 * @param model              the phonetic model
 * @param littlevoiceVersion server version
 * @param mode               "match" or "gop": see {@link ScoreModes}
 * @param gopThreshold       gop mode: the threshold used, else null
 * @param meanScore          gop mode: mean word score 0-100, else null
 * @param expectedIpa        expected IPA
 * @param heardIpa           IPA heard
 * @param heardIpaRaw        the model's raw output
 * @param phoneErrorRate     phone error rate
 * @param counts             sound counts behind the error rate
 * @param tolerance          errors allowed per word
 * @param words              per-word results (never null)
 * @param alignment          the sound alignment (never null)
 * @param durationS          audio duration in seconds
 * @param inferenceS         model inference time in seconds
 * @param processingS        total processing time in seconds
 * @param notes              notes from the server (never null)
 * @param usage              usage report, or null on a keyless server
 * @param raw                the raw JSON body
 */
public record ScoreResult(
        ModelInfo model,
        String littlevoiceVersion,
        String mode,
        Double gopThreshold,
        Integer meanScore,
        String expectedIpa,
        String heardIpa,
        String heardIpaRaw,
        double phoneErrorRate,
        PhoneCounts counts,
        int tolerance,
        List<ScoredWord> words,
        List<AlignmentOp> alignment,
        double durationS,
        double inferenceS,
        double processingS,
        List<String> notes,
        Usage usage,
        JsonNode raw) {
    /** Normalises absent lists to empty ones. */
    public ScoreResult {
        words = Nulls.list(words);
        alignment = Nulls.list(alignment);
        notes = Nulls.list(notes);
    }
}
