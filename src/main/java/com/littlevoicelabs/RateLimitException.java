package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;

/** HTTP 429: {@link #getCode()} is "rate_limited" or "too_many_concurrent" (retried) or "daily_passage_limit" (not retried). */
public class RateLimitException extends ApiException {
    private static final long serialVersionUID = 1L;

    /**
     * @param status     HTTP status
     * @param code       error code
     * @param message    error message
     * @param docsUrl    documentation link, or null
     * @param buyUrl     link to buy minutes, or null
     * @param retryAfter seconds from the Retry-After header, or null
     * @param usage      usage report, or null
     * @param body       raw response body text
     * @param bodyJson   parsed body, or null
     */
    public RateLimitException(int status, String code, String message, String docsUrl, String buyUrl,
            Double retryAfter, Usage usage, String body, JsonNode bodyJson) {
        super(status, code, message, docsUrl, buyUrl, retryAfter, usage, body, bodyJson);
    }
}
