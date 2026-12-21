package com.littlevoicelabs;

/**
 * Values in {@link ExplainResult#flags()}: reasons an explanation result needs care.
 *
 * <p>The model fields stay plain strings so a value a newer server adds still parses:
 * compare against these constants and treat anything else as unknown.
 */
public final class ExplainFlags {
    /** Background noise was high enough to affect the result. */
    public static final String NOISY_AUDIO = "noisy_audio";

    /** A long stretch of speech had to be cut without a pause. */
    public static final String FORCED_CHUNK_CUT = "forced_chunk_cut";

    /** The word model recognised no words. */
    public static final String NO_WORDS_RECOGNISED = "no_words_recognised";

    /** Some words have no confidence: {@link ExplainWord#confidence()} is null for them. */
    public static final String CONFIDENCE_UNAVAILABLE = "confidence_unavailable";

    private ExplainFlags() {
    }
}
