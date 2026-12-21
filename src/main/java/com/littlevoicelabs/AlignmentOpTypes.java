package com.littlevoicelabs;

/**
 * Values of {@link AlignmentOp#type()}: each step of the expected-to-heard alignment.
 *
 * <p>The model fields stay plain strings so a value a newer server adds still parses:
 * compare against these constants and treat anything else as unknown.
 */
public final class AlignmentOpTypes {
    /** The expected sound was heard. */
    public static final String MATCH = "match";

    /** A different sound was heard. */
    public static final String SUBSTITUTION = PhoneErrorTypes.SUBSTITUTION;

    /** An expected sound wasn't heard. */
    public static final String DELETION = PhoneErrorTypes.DELETION;

    /** An extra sound was heard. */
    public static final String INSERTION = PhoneErrorTypes.INSERTION;

    private AlignmentOpTypes() {
    }
}
