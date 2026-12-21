package com.littlevoicelabs;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

/**
 * The usage report included on every keyed response (successes and errors alike).
 * Costs are estimates; the invoice is the bill.
 *
 * @param tier                        account tier, e.g. "free", "payg", "custom"
 * @param pricePlan                   price plan slug
 * @param rateUsdPerMinute            price per audio minute in USD
 * @param thisCallSeconds             seconds billed for this call
 * @param thisCallCostUsd             cost of this call in USD
 * @param requestsPerMinuteLimit      requests a minute allowed for the key
 * @param requestsRemainingThisMinute requests left this minute, or null
 * @param minutesUsed                 minutes used this period
 * @param minutesUsedPeriod           the period {@code minutesUsed} covers
 * @param minutesRemaining            minutes left, or null when {@link #minutesUnlimited()} is true
 * @param minutesUnlimited            true when the server reports {@code "unlimited"} (Custom tier)
 * @param nextExpiry                  date the next prepaid minute pack expires (ISO date), or null
 * @param cycleCostUsd                Custom tier: cost so far this billing cycle, or null
 * @param cycleEnds                   Custom tier: when the billing cycle ends (ISO 8601), or null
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
        Double minutesRemaining,
        boolean minutesUnlimited,
        String nextExpiry,
        Double cycleCostUsd,
        String cycleEnds) {}
