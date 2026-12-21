package com.littlevoicelabs;

/**
 * Values for {@link ScoreRequest.Builder#mode(String)} and {@link ScoreResult#mode()}.
 *
 * <p>The model fields stay plain strings so a value a newer server adds still parses:
 * compare against these constants and treat anything else as unknown.
 */
public final class ScoreModes {
    /** The default: the sounds heard, and the sound errors in each word. */
    public static final String MATCH = "match";

    /** Also a 0-100 goodness-of-pronunciation score for each word and each sound. */
    public static final String GOP = "gop";

    private ScoreModes() {
    }
}
