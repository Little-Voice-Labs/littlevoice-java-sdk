package com.littlevoicelabs;

/**
 * When minutes expire, from {@link PricingResult#expiry()}.
 *
 * @param months               months after purchase that bought minutes expire
 * @param appliesToFreeMinutes whether free minutes expire the same way
 */
public record PricingExpiry(int months, boolean appliesToFreeMinutes) {}
