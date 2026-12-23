package com.littlevoicelabs;

/**
 * How audio is billed, from {@link PricingResult#billing()}.
 *
 * @param unit             the billing unit, "second"
 * @param minimumSeconds   the fewest seconds billed for one call
 * @param roundUpToSeconds each call's length is rounded up to a multiple of this many seconds
 */
public record PricingBilling(String unit, int minimumSeconds, int roundUpToSeconds) {}
