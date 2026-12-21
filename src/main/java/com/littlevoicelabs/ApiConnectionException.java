package com.littlevoicelabs;

/** The request failed without an HTTP response (network error, DNS, refused connection). Retried. */
public class ApiConnectionException extends LittleVoiceException {
    private static final long serialVersionUID = 1L;

    /**
     * @param message the message
     * @param cause   the underlying I/O error
     */
    public ApiConnectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
