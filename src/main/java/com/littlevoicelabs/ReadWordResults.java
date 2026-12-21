package com.littlevoicelabs;

/**
 * Values of {@link ReadWord#result()}: how each passage word was read.
 *
 * <p>The model fields stay plain strings so a value a newer server adds still parses:
 * compare against these constants and treat anything else as unknown.
 */
public final class ReadWordResults {
    /** Read as written. */
    public static final String CORRECT = "correct";

    /** Another word was said instead (see {@link ReadWord#said()}). */
    public static final String SUBSTITUTION = "substitution";

    /** Skipped. */
    public static final String OMISSION = "omission";

    /** Misread, then corrected (see {@link ReadWord#said()}). Counts as correct. */
    public static final String SELF_CORRECTION = "self_correction";

    /** After the last word the reader attempted. */
    public static final String NOT_REACHED = "not_reached";

    /** The word model heard the word, but its sounds didn't match. Counts as correct; worth a listen. */
    public static final String POSSIBLE_MISREAD = "possible_misread";

    private ReadWordResults() {
    }
}
