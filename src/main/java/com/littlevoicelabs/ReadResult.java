package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Result of {@code POST /v1/read}: a passage reading with per-word results, accuracy and words
 * correct per minute. Scores support a teacher's judgment; they are not a diagnosis or placement
 * decision.
 *
 * @param littlevoiceVersion    server version
 * @param passage               the passage as sent, punctuation included; {@code words} has one
 *                              entry per word of it, in order
 * @param passageWords          words in the passage
 * @param attemptedWords        words attempted
 * @param correctWords          words read correctly
 * @param possibleMisreadWords  words flagged as possible misreads
 * @param accuracy              accuracy, or null
 * @param wordsCorrectPerMinute words correct per minute, or null
 * @param readingSeconds        seconds spent reading, or null
 * @param words                 per-word results (never null)
 * @param insertions            added words (never null)
 * @param flags                 flags such as "noisy_audio" (never null): see {@link ReadFlags}
 * @param notes                 notes from the server (never null)
 * @param transcript            what the word model heard
 * @param chunks                audio chunks (never null)
 * @param audioQuality          audio quality estimate
 * @param misreadThreshold      the misread threshold used
 * @param durationS             audio duration in seconds
 * @param phoneticS             phonetic model time in seconds
 * @param phoneticOn            where the phonetic model ran
 * @param wordServiceS          word service time in seconds
 * @param gpuSeconds            GPU seconds, or null
 * @param processingS           total processing time in seconds
 * @param usage                 usage report, or null on a keyless server
 * @param raw                   the raw JSON body
 */
public record ReadResult(
        String littlevoiceVersion,
        String passage,
        int passageWords,
        int attemptedWords,
        int correctWords,
        int possibleMisreadWords,
        Double accuracy,
        Double wordsCorrectPerMinute,
        Double readingSeconds,
        List<ReadWord> words,
        List<Insertion> insertions,
        List<String> flags,
        List<String> notes,
        String transcript,
        List<Chunk> chunks,
        AudioQuality audioQuality,
        double misreadThreshold,
        double durationS,
        double phoneticS,
        String phoneticOn,
        double wordServiceS,
        Double gpuSeconds,
        double processingS,
        Usage usage,
        JsonNode raw) {
    /** Normalises absent lists to empty ones. */
    public ReadResult {
        words = Nulls.list(words);
        insertions = Nulls.list(insertions);
        flags = Nulls.list(flags);
        notes = Nulls.list(notes);
        chunks = Nulls.list(chunks);
    }
}
