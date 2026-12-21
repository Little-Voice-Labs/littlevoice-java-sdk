package com.littlevoicelabs;

/**
 * Values of {@link SelfCorrection#type()}.
 *
 * <p>The model fields stay plain strings so a value a newer server adds still parses:
 * compare against these constants and treat anything else as unknown.
 */
public final class SelfCorrectionTypes {
    /** The same one to three words said twice in a row, such as "if if" or "I was I was". */
    public static final String REPEAT = "repeat";

    /** A correction word such as "no", "wait" or "I mean", followed by a rewording. */
    public static final String RESTART = "restart";

    private SelfCorrectionTypes() {
    }
}
