package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Result of {@code GET /v1/offers}: your account's private custom offers that can be bought now.
 *
 * @param offers the open offers (never null; empty when there are none)
 * @param usage  usage report, or null on a keyless server
 * @param raw    the raw JSON body
 */
public record OffersResult(List<Offer> offers, Usage usage, JsonNode raw) {
    /** Normalises an absent list to an empty one. */
    public OffersResult {
        offers = Nulls.list(offers);
    }
}
