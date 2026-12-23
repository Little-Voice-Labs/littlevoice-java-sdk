package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Result of {@code GET /v1/purchases}: your recent purchases, newest first (up to 20).
 *
 * @param purchases the purchases (never null; empty when there are none)
 * @param usage     usage report, or null on a keyless server
 * @param raw       the raw JSON body
 */
public record PurchasesResult(List<Purchase> purchases, Usage usage, JsonNode raw) {
    /** Normalises an absent list to an empty one. */
    public PurchasesResult {
        purchases = Nulls.list(purchases);
    }
}
