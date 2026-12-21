package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Server health from {@code GET /healthz}. Returned for HTTP 200 and 503 alike; on 503
 * {@link #status()} is "loading" (model still loading) or "error".
 *
 * @param status             "ok", "loading" or "error": see {@link HealthStatuses}
 * @param detail             error detail, or null
 * @param threads            inference threads, or null
 * @param model              the phonetic model
 * @param littlevoiceVersion server version
 * @param wordService        "up", "down" or "configured": see {@link WordServiceStatuses}
 * @param wordModel          the word model, or null
 * @param raw                the raw JSON body
 */
public record Health(
        String status,
        String detail,
        Integer threads,
        ModelInfo model,
        String littlevoiceVersion,
        String wordService,
        ModelInfo wordModel,
        JsonNode raw) {
    /** @return true when the status is "ok" */
    public boolean isOk() {
        return HealthStatuses.OK.equals(status);
    }
}
