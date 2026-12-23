package com.littlevoicelabs;

/**
 * What a checkout is for, from {@link CheckoutResult#purchase()}. Exactly one of {@code packCode}
 * and {@code offerId} is set.
 *
 * @param packCode         the pack, or null for a custom offer
 * @param offerId          the custom offer, or null for a pack
 * @param name             display name
 * @param minutes          minutes being bought
 * @param priceUsd         price in USD as a decimal string, e.g. "10.00"
 * @param priceBookVersion version of the price book the price comes from
 */
public record CheckoutPurchase(
        String packCode,
        String offerId,
        String name,
        int minutes,
        String priceUsd,
        int priceBookVersion) {}
