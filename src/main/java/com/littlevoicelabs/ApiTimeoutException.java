package com.littlevoicelabs;

/** An attempt exceeded the client's per-attempt timeout. Retried. */
public class ApiTimeoutException extends ApiConnectionException {
    private static final long serialVersionUID = 1L;

    /**
     * @param message the message
     * @param cause   the underlying timeout
     */
    public ApiTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
