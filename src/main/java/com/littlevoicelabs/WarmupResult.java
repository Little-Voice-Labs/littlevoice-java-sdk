package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * The answer from {@code POST /v1/warmup} (HTTP 202). The endpoint is keyless, so there is no
 * usage block.
 *
 * @param status "warming", "warm" or "skipped": see {@link WarmupStatuses}
 * @param raw    the raw JSON body
 */
public record WarmupResult(String status, JsonNode raw) {
}
