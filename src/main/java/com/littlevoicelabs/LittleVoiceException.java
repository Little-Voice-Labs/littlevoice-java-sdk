package com.littlevoicelabs;

/** Base class of every exception the SDK throws (argument errors aside, which are {@link IllegalArgumentException}). */
public class LittleVoiceException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * @param message the message
     * @param cause   the cause, or null
     */
    public LittleVoiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
