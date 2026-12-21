package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;

/** HTTP 402: the prepaid balance is too low. Never retried; see {@link #getBuyUrl()}. */
public class InsufficientMinutesException extends ApiException {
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
    public InsufficientMinutesException(int status, String code, String message, String docsUrl, String buyUrl,
            Double retryAfter, Usage usage, String body, JsonNode bodyJson) {
        super(status, code, message, docsUrl, buyUrl, retryAfter, usage, body, bodyJson);
    }
}
