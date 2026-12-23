package com.littlevoicelabs;

/**
 * Values of {@link Purchase#status()}.
 *
 * <p>The field stays a plain string so a value a newer server adds still parses: compare against
 * these constants and treat anything else as unknown.
 */
public final class PurchaseStatuses {
    /** The checkout was started and hasn't been paid yet. */
    public static final String OPEN = "open";

    /** Paid by bank transfer that hasn't cleared yet; the minutes are added when it does. */
    public static final String PAYMENT_PENDING = "payment_pending";

    /** Paid; the minutes have been added. */
    public static final String PAID = "paid";

    /** The payment failed. */
    public static final String FAILED = "failed";

    /** The checkout expired unpaid. */
    public static final String EXPIRED = "expired";

    private PurchaseStatuses() {
    }
}
