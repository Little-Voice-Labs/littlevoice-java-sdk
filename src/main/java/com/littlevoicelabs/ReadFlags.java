package com.littlevoicelabs;

/**
 * Values in {@link ReadResult#flags()}: reasons a reading result needs care.
 *
 * <p>The model fields stay plain strings so a value a newer server adds still parses:
 * compare against these constants and treat anything else as unknown.
 */
public final class ReadFlags {
    /** Background noise was high enough to affect the result. */
    public static final String NOISY_AUDIO = "noisy_audio";

    /** A long stretch of speech had to be cut without a pause. */
    public static final String FORCED_CHUNK_CUT = "forced_chunk_cut";

    /** The word model recognised no words. */
    public static final String NO_WORDS_RECOGNISED = "no_words_recognised";

    /** Some words were marked {@link ReadWordResults#SELF_CORRECTION}, which is a heuristic. */
    public static final String SELF_CORRECTION_HEURISTIC = "self_correction_heuristic";

    /** Some words were marked {@link ReadWordResults#POSSIBLE_MISREAD}. */
    public static final String POSSIBLE_MISREAD = "possible_misread";

    /** Words were attempted but no reading time could be measured, so there is no words-correct-per-minute. */
    public static final String NO_TIMING = "no_timing";

    private ReadFlags() {
    }
}
