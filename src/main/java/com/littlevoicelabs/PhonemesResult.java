package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Result of {@code POST /v1/phonemes}: the IPA the model heard, with symbol timings.
 *
 * @param model              the phonetic model
 * @param littlevoiceVersion server version
 * @param heardIpa           IPA heard, in scoring form
 * @param heardIpaRaw        the model's raw output
 * @param symbols            each symbol with its time span (never null)
 * @param durationS          audio duration in seconds
 * @param inferenceS         model inference time in seconds
 * @param processingS        total processing time in seconds
 * @param usage              usage report, or null on a keyless server
 * @param raw                the raw JSON body
 */
public record PhonemesResult(
        ModelInfo model,
        String littlevoiceVersion,
        String heardIpa,
        String heardIpaRaw,
        List<Symbol> symbols,
        double durationS,
        double inferenceS,
        double processingS,
        Usage usage,
        JsonNode raw) {
    /** Normalises absent lists to empty ones. */
    public PhonemesResult {
        symbols = Nulls.list(symbols);
    }
}
