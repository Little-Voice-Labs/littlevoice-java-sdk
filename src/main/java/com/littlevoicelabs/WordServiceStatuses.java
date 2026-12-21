package com.littlevoicelabs;

/**
 * Values of {@link Health#wordService()}: whether reading and transcription are available.
 *
 * <p>The model fields stay plain strings so a value a newer server adds still parses:
 * compare against these constants and treat anything else as unknown.
 */
public final class WordServiceStatuses {
    /** Available. */
    public static final String UP = "up";

    /** Unavailable: read and transcribe fail with {@link ErrorCodes#WORD_SERVICE_UNAVAILABLE}. */
    public static final String DOWN = "down";

    /** Configured but not probed (probing would start a GPU); assumed up until a call fails. */
    public static final String CONFIGURED = "configured";

    private WordServiceStatuses() {
    }
}
