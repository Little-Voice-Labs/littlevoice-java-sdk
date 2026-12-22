package com.littlevoicelabs;

/**
 * Values of {@link WarmupResult#status()}.
 *
 * <p>The field stays a plain string so a value a newer server adds still parses: compare against
 * these constants and treat anything else as unknown.
 */
public final class WarmupStatuses {
    /** The word model is starting in the background. */
    public static final String WARMING = "warming";

    /** The word model is already warm. */
    public static final String WARM = "warm";

    /** Nothing to warm: this server has no word model configured. */
    public static final String SKIPPED = "skipped";

    private WarmupStatuses() {
    }
}
