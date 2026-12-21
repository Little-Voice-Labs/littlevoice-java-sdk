package com.littlevoicelabs;

/**
 * Values of {@link Insertion#type()}: words said that aren't in the passage.
 *
 * <p>The model fields stay plain strings so a value a newer server adds still parses:
 * compare against these constants and treat anything else as unknown.
 */
public final class InsertionTypes {
    /** An extra word, such as "um". */
    public static final String INSERTION = "insertion";

    /** A passage word said again. */
    public static final String REPETITION = "repetition";

    private InsertionTypes() {
    }
}
