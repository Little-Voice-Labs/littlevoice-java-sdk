package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * The server answered with a non-2xx status. {@link #getMessage()} is the server's message.
 * Subclasses cover 401, 402, 403 and 429.
 */
public class ApiException extends LittleVoiceException {
    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;
    private final String docsUrl;
    private final String buyUrl;
    private final Double retryAfter;
    private final transient Usage usage;
    private final String body;
    private final transient JsonNode bodyJson;

    /**
     * @param status     HTTP status
     * @param code       error code, e.g. "rate_limited"; "http_error" when the body had no error object
     * @param message    error message
     * @param docsUrl    documentation link, or null
     * @param buyUrl     link to buy minutes, or null
     * @param retryAfter seconds from the Retry-After header, or null
     * @param usage      usage report, or null
     * @param body       raw response body text
     * @param bodyJson   parsed body, or null when it was not JSON
     */
    public ApiException(int status, String code, String message, String docsUrl, String buyUrl,
                        Double retryAfter, Usage usage, String body, JsonNode bodyJson) {
        super(message, null);
        this.status = status;
        this.code = code;
        this.docsUrl = docsUrl;
        this.buyUrl = buyUrl;
        this.retryAfter = retryAfter;
        this.usage = usage;
        this.body = body;
        this.bodyJson = bodyJson;
    }

    /** @return the HTTP status */
    public int getStatus() {
        return status;
    }

    /** @return the error code, e.g. "invalid_api_key", "rate_limited"; "http_error" for a non-API body. See {@link ErrorCodes}. */
    public String getCode() {
        return code;
    }

    /** @return a documentation link, or null */
    public String getDocsUrl() {
        return docsUrl;
    }

    /** @return a link to buy minutes (402), or null */
    public String getBuyUrl() {
        return buyUrl;
    }

    /** @return seconds from the Retry-After header, or null */
    public Double getRetryAfter() {
        return retryAfter;
    }

    /** @return the usage report sent with the error, or null */
    public Usage getUsage() {
        return usage;
    }

    /** @return the raw response body text */
    public String getBody() {
        return body;
    }

    /** @return the parsed response body, or null when it was not JSON */
    public JsonNode getBodyJson() {
        return bodyJson;
    }

    @Override
    public String toString() {
        return getClass().getName() + ": HTTP " + status + " " + code + ": " + getMessage();
    }
}
