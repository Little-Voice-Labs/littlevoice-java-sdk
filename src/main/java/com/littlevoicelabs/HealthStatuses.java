package com.littlevoicelabs;

/**
 * Values of {@link Health#status()}.
 *
 * <p>The model fields stay plain strings so a value a newer server adds still parses:
 * compare against these constants and treat anything else as unknown.
 */
public final class HealthStatuses {
    /** Ready. */
    public static final String OK = "ok";

    /** The model is still loading (the server answers 503). */
    public static final String LOADING = "loading";

    /** The model failed to load (see {@link Health#detail()}). */
    public static final String ERROR = "error";

    private HealthStatuses() {
    }
}
