package com.littlevoicelabs;

/**
 * A pack of minutes on sale, from {@link PricingResult#packs()}. Money and rates are decimal
 * strings, exactly as the server sends them.
 *
 * @param code               the pack code to pass to {@link CheckoutRequest#pack(String)}, e.g. "starter"
 * @param name               display name, e.g. "Starter"
 * @param minutes            minutes in the pack
 * @param priceCents         price in cents
 * @param priceUsd           price in USD as a decimal string, e.g. "10.00"
 * @param rateCentsPerMinute rate in cents per minute as a decimal string, e.g. "5"
 * @param rateUsdPerMinute   rate in USD per minute as a decimal string, e.g. "0.05"
 */
public record PricePack(
        String code,
        String name,
        int minutes,
        int priceCents,
        String priceUsd,
        String rateCentsPerMinute,
        String rateUsdPerMinute) {}
