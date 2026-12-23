package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Result of {@code POST /v1/checkout} (HTTP 201). Open {@code checkoutUrl} in a browser to pay; the
 * minutes are added once payment clears (see {@link LittleVoice#purchases()}).
 *
 * @param checkoutId  the checkout id; the purchase shows under this id in {@link LittleVoice#purchases()}
 * @param checkoutUrl the payment page to open in a browser
 * @param purchase    what is being bought
 * @param usage       usage report, or null
 * @param raw         the raw JSON body
 */
public record CheckoutResult(
        String checkoutId,
        String checkoutUrl,
        CheckoutPurchase purchase,
        Usage usage,
        JsonNode raw) {
}
