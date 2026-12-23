package com.littlevoicelabs;

/**
 * One purchase, from {@link PurchasesResult#purchases()}. Exactly one of {@code packCode} and
 * {@code offerId} is set.
 *
 * @param checkoutId the checkout id, as {@link CheckoutResult#checkoutId()} returned it
 * @param packCode   the pack bought, or null for a custom offer
 * @param offerId    the custom offer bought, or null for a pack
 * @param name       display name
 * @param minutes    minutes bought
 * @param priceUsd   price in USD as a decimal string, e.g. "10.00"
 * @param status     "open", "payment_pending", "paid", "failed" or "expired": see {@link PurchaseStatuses}
 * @param createdAt  when the checkout started (ISO 8601)
 * @param paidAt     when it was paid (ISO 8601), or null if it hasn't been
 */
public record Purchase(
        String checkoutId,
        String packCode,
        String offerId,
        String name,
        int minutes,
        String priceUsd,
        String status,
        String createdAt,
        String paidAt) {}
