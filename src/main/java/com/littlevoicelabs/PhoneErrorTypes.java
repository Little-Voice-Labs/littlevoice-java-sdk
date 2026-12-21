package com.littlevoicelabs;

/**
 * Values of {@link PhoneError#type()}: the sound errors in a scored word.
 *
 * <p>The model fields stay plain strings so a value a newer server adds still parses:
 * compare against these constants and treat anything else as unknown.
 */
public final class PhoneErrorTypes {
    /** A different sound was heard. */
    public static final String SUBSTITUTION = "substitution";

    /** An expected sound wasn't heard. */
    public static final String DELETION = "deletion";

    /** An extra sound was heard. */
    public static final String INSERTION = "insertion";

    private PhoneErrorTypes() {
    }
}
