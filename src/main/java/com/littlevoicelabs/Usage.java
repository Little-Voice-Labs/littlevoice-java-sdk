package com.littlevoicelabs;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

/**
 * The usage report included on every keyed response (successes and errors alike).
 * Every tier is prepaid, Custom included, so {@code minutesRemaining} is always a number.
 *
 * @param tier                        account tier, e.g. "free", "payg", "custom"
 * @param pricePlan                   price plan slug
 * @param rateUsdPerMinute            rate actually paid per audio minute in USD for this call; may be blended (e.g. 0.04333)
 * @param thisCallSeconds             seconds billed for this call
 * @param thisCallCostUsd             cost of this call in USD
 * @param requestsPerMinuteLimit      requests a minute allowed for the key
 * @param requestsRemainingThisMinute requests left this minute, or null
 * @param minutesUsed                 minutes used this period
 * @param minutesUsedPeriod           the period {@code minutesUsed} covers: "lifetime" (Free) or
 *                                    "calendar_month" (Pay as you go and Custom)
 * @param minutesRemaining            prepaid minutes left
 * @param nextExpiry                  when the soonest-expiring minutes expire (YYYY-MM-DD), on any tier;
 *                                    null when no minutes have an expiry date
 */
@JsonDeserialize(using = UsageDeserializer.class)
public record Usage(
        String tier,
        String pricePlan,
        double rateUsdPerMinute,
        int thisCallSeconds,
        double thisCallCostUsd,
        int requestsPerMinuteLimit,
        Integer requestsRemainingThisMinute,
        double minutesUsed,
        String minutesUsedPeriod,
        double minutesRemaining,
        String nextExpiry) {}
