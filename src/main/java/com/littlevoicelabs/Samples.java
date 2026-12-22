package com.littlevoicelabs;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Sample recordings bundled with the SDK, so a first call needs no recording of your own.
 *
 * <pre>{@code
 * LittleVoice lv = LittleVoice.builder().build();
 * ScoreResult r = lv.score(Samples.word().audio(), Samples.word().text());
 * }</pre>
 *
 * <p>The clips are Ogg Opus. They are synthetic adult speech (Piper, public-domain LJSpeech
 * voice), for trying the API; not children's speech, so results on them say nothing about how
 * the API does on real children.
 */
public final class Samples {
    private Samples() {}

    /**
     * Someone saying "ship red". Both words score 100 with {@code scores(true)}.
     *
     * @param audio    the recording (a fresh copy on every call)
     * @param filename the upload filename, {@code word.ogg}
     * @param text     the words said, {@code "ship red"}
     */
    public record WordSample(byte[] audio, String filename, String text) {}

    /**
     * A reading of a two-sentence passage with one planted error: "hat" said for "mat".
     *
     * @param audio    the recording (a fresh copy on every call)
     * @param filename the upload filename, {@code reading.ogg}
     * @param passage  the passage that was read
     */
    public record ReadingSample(byte[] audio, String filename, String passage) {}

    /**
     * An explanation of how to solve 23 + 18 that says all three key terms.
     *
     * @param audio    the recording (a fresh copy on every call)
     * @param filename the upload filename, {@code explanation.ogg}
     * @param prompt   the question asked
     * @param keyTerms the terms to look for: tens, regroup, because
     */
    public record ExplanationSample(byte[] audio, String filename, String prompt, List<String> keyTerms) {}

    /**
     * A short clip of "ship red", for {@code score} and {@code phonemes}.
     *
     * @return the sample
     */
    public static WordSample word() {
        return new WordSample(load("word.ogg"), "word.ogg", "ship red");
    }

    /**
     * A passage reading, for {@code read} and {@code transcribe}. The clip says "hat" for "mat".
     *
     * @return the sample
     */
    public static ReadingSample reading() {
        return new ReadingSample(load("reading.ogg"), "reading.ogg",
                "The cat sat on the mat. It was a sunny day, so the cat went to sleep in the sun.");
    }

    /**
     * An explanation of how 23 + 18 was solved, for {@code explain}.
     *
     * @return the sample
     */
    public static ExplanationSample explanation() {
        return new ExplanationSample(load("explanation.ogg"), "explanation.ogg",
                "How did you solve 23 + 18?", List.of("tens", "regroup", "because"));
    }

    private static byte[] load(String name) {
        try (InputStream in = Samples.class.getResourceAsStream("samples/" + name)) {
            if (in == null) {
                throw new IllegalStateException("sample " + name + " is missing from the SDK jar");
            }
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read sample " + name, e);
        }
    }
}
