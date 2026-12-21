package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Result of {@code POST /v1/explain}: a child's spoken explanation as their exact words with
 * timings, pauses, fillers, self-corrections, key terms and word confidence. These are features,
 * not scores; they support a teacher's judgment and are not a diagnosis or placement decision.
 *
 * <p>Times are seconds from the start of the audio. Word indexes ({@code afterWord},
 * {@code beforeWord}, {@code index}, {@link SelfCorrection#words()}) index into {@link #words()}.
 *
 * @param models             the word and phonetic models
 * @param littlevoiceVersion server version
 * @param transcript         the child's words, fillers and restarts included
 * @param words              each word with its times and confidence (never null)
 * @param timing             speaking time, rate and pauses
 * @param fillers            fillers said and inferred
 * @param selfCorrections    repeats and restarts (never null)
 * @param keyTerms           whether and when each requested key term was said, in request order (never null)
 * @param lowConfidenceWords words the word model was unsure of (never null)
 * @param flags              flags such as "noisy_audio" (never null): see {@link ExplainFlags}
 * @param notes              notes from the server (never null)
 * @param chunks             audio chunks (never null)
 * @param audioQuality       audio quality estimate
 * @param durationS          audio duration in seconds
 * @param phoneticS          phonetic model time in seconds
 * @param phoneticOn         where the phonetic model ran, "gpu" or "cpu"
 * @param wordServiceS       word service time in seconds
 * @param gpuSeconds         GPU seconds, or null
 * @param processingS        total processing time in seconds
 * @param prompt             the prompt as sent, or null
 * @param usage              usage report, or null on a keyless server
 * @param raw                the raw JSON body
 */
public record ExplainResult(
        ReadModels models,
        String littlevoiceVersion,
        String transcript,
        List<ExplainWord> words,
        ExplainTiming timing,
        Fillers fillers,
        List<SelfCorrection> selfCorrections,
        List<KeyTerm> keyTerms,
        List<LowConfidenceWord> lowConfidenceWords,
        List<String> flags,
        List<String> notes,
        List<Chunk> chunks,
        AudioQuality audioQuality,
        double durationS,
        double phoneticS,
        String phoneticOn,
        double wordServiceS,
        Double gpuSeconds,
        double processingS,
        String prompt,
        Usage usage,
        JsonNode raw) {
    /** Normalises absent lists to empty ones. */
    public ExplainResult {
        words = Nulls.list(words);
        selfCorrections = Nulls.list(selfCorrections);
        keyTerms = Nulls.list(keyTerms);
        lowConfidenceWords = Nulls.list(lowConfidenceWords);
        flags = Nulls.list(flags);
        notes = Nulls.list(notes);
        chunks = Nulls.list(chunks);
    }
}
