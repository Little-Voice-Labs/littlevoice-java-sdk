package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Result of {@code POST /v1/transcribe}: a word transcript with chunk boundaries.
 *
 * @param models             the word model
 * @param littlevoiceVersion server version
 * @param text               the transcript
 * @param chunks             audio chunks (never null)
 * @param audioQuality       audio quality estimate
 * @param durationS          audio duration in seconds
 * @param wordServiceS       word service time in seconds
 * @param gpuSeconds         GPU seconds, or null
 * @param processingS        total processing time in seconds
 * @param usage              usage report, or null on a keyless server
 * @param raw                the raw JSON body
 */
public record TranscribeResult(
        ReadModels models,
        String littlevoiceVersion,
        String text,
        List<Chunk> chunks,
        AudioQuality audioQuality,
        double durationS,
        double wordServiceS,
        Double gpuSeconds,
        double processingS,
        Usage usage,
        JsonNode raw) {
    /** Normalises absent lists to empty ones. */
    public TranscribeResult {
        chunks = Nulls.list(chunks);
    }
}
