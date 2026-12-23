package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Result of {@code GET /v1/pricing}: the packs on sale, their rates and the free minutes. The
 * endpoint is public, so there is no usage block. Money and rates are decimal strings, exactly as
 * the server sends them: parse them with {@link java.math.BigDecimal#BigDecimal(String)}, never as a double.
 *
 * @param currency             ISO currency code, e.g. "usd"
 * @param priceBookVersion     version of the price book these prices come from
 * @param freeMinutes          free minutes a new account gets
 * @param freeMinutesNeedCard  whether the free minutes need a card on file
 * @param billing              how audio is billed
 * @param packs                the packs on sale, smallest first (never null)
 * @param expiry               when bought (and free) minutes expire
 * @param raw                  the raw JSON body
 */
public record PricingResult(
        String currency,
        int priceBookVersion,
        int freeMinutes,
        boolean freeMinutesNeedCard,
        PricingBilling billing,
        List<PricePack> packs,
        PricingExpiry expiry,
        JsonNode raw) {
    /** Normalises an absent list to an empty one. */
    public PricingResult {
        packs = Nulls.list(packs);
    }
}
