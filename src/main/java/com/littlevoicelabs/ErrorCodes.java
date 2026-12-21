package com.littlevoicelabs;

/**
 * Values of {@link ApiException#getCode()}.
 *
 * <p>The model fields stay plain strings so a value a newer server adds still parses:
 * compare against these constants and treat anything else as unknown.
 */
public final class ErrorCodes {
    /** 401: the API key is missing, invalid or revoked ({@link AuthenticationException}). */
    public static final String INVALID_API_KEY = "invalid_api_key";

    /** 402: not enough minutes for this recording; retrying won't help ({@link InsufficientMinutesException}). */
    public static final String INSUFFICIENT_MINUTES = "insufficient_minutes";

    /** 403: the account is suspended ({@link PermissionDeniedException}). */
    public static final String ACCOUNT_SUSPENDED = "account_suspended";

    /** 429: too many requests this minute. Retried automatically ({@link RateLimitException}). */
    public static final String RATE_LIMITED = "rate_limited";

    /** 429: too many requests running at once. Retried automatically ({@link RateLimitException}). */
    public static final String TOO_MANY_CONCURRENT = "too_many_concurrent";

    /** 429: a free key's passage reads for today are used up; resets at midnight UTC. Not retried ({@link RateLimitException}). */
    public static final String DAILY_PASSAGE_LIMIT = "daily_passage_limit";

    /** 413: over the length limit for this endpoint. */
    public static final String AUDIO_TOO_LONG = "audio_too_long";

    /** 422: under 0.3 seconds, or empty. */
    public static final String AUDIO_TOO_SHORT = "audio_too_short";

    /** 415: the audio couldn't be decoded. */
    public static final String UNSUPPORTED_FORMAT = "unsupported_format";

    /** 422: no speech was found in the recording. */
    public static final String NO_SPEECH = "no_speech";

    /** 400: {@code expected_ipa} has symbols Little Voice doesn't support. */
    public static final String BAD_IPA = "bad_ipa";

    /** 422: a field is missing or out of range. */
    public static final String BAD_REQUEST = "bad_request";

    /** 503: the word model is unavailable; read and transcribe fail, phoneme endpoints still work. */
    public static final String WORD_SERVICE_UNAVAILABLE = "word_service_unavailable";

    /** 503: the API can't check keys right now. Retried automatically. */
    public static final String SERVICE_UNAVAILABLE = "service_unavailable";

    /** 503: the phonetic model hasn't finished loading. Retried automatically. */
    public static final String MODEL_NOT_LOADED = "model_not_loaded";

    /** 404: no such endpoint. */
    public static final String NOT_FOUND = "not_found";

    /** Any other HTTP error, including responses with no Little Voice error body (e.g. a proxy page). */
    public static final String HTTP_ERROR = "http_error";

    private ErrorCodes() {
    }
}
