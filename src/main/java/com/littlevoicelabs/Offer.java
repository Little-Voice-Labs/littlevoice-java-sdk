package com.littlevoicelabs;

/**
 * A custom offer for your account, from {@link OffersResult#offers()}. Money and rates are decimal
 * strings, exactly as the server sends them.
 *
 * @param id               the offer id to pass to {@link CheckoutRequest#offer(String)}
 * @param name             display name
 * @param minutes          minutes in the offer
 * @param rateUsdPerMinute rate in USD per minute as a decimal string, e.g. "0.035"
 * @param priceUsd         price in USD as a decimal string, e.g. "1750.00"
 * @param lastBuyOn        the last day it can be bought (YYYY-MM-DD), or null when it doesn't end
 */
public record Offer(
        String id,
        String name,
        int minutes,
        String rateUsdPerMinute,
        String priceUsd,
        String lastBuyOn) {}
