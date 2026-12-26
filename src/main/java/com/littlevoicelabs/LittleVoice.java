package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Client for the Little Voice API, which scores children's speech.
 *
 * <pre>{@code
 * LittleVoice lv = LittleVoice.builder().build();   // reads LITTLEVOICE_API_KEY
 * ScoreResult r = lv.score(Samples.word().audio(), Samples.word().text());
 * ScoreResult mine = lv.score("ship.wav", "ship");  // a file path, an http(s) URL or byte[]
 * }</pre>
 *
 * <p>Audio can be a file path ({@code String} or {@link Path}), an http(s) URL ({@code String} or
 * {@link URI}, in the request builders), {@code byte[]} or an {@link InputStream}. A URL is
 * downloaded once, before the API request, without your API key.
 *
 * <p>Instances are thread-safe and meant to be reused. Every method throws an unchecked
 * {@link LittleVoiceException} subclass on failure; connection errors, timeouts, 408/502/503/504
 * and 429 {@code rate_limited}/{@code too_many_concurrent} are retried up to {@code maxRetries} times
 * ({@link #warmup()} throws a 429 at once; {@link #checkout(CheckoutRequest)} is never retried).
 *
 * <p>Scores support a teacher's judgment; they are not a diagnosis or placement decision.
 */
public final class LittleVoice {
    /** SDK version. */
    public static final String VERSION = "0.1.0";
    /** The hosted API. */
    public static final String DEFAULT_BASE_URL = "https://api.littlevoicelabs.com";
    /** Default per-attempt timeout: a 3-minute reading plus a GPU cold start. */
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(300);
    /** Default retries after the first attempt. */
    public static final int DEFAULT_MAX_RETRIES = 2;

    static final String USER_AGENT = "littlevoice-java/" + VERSION;
    private static final double MAX_RETRY_AFTER_SECONDS = 60;

    /** Waits between retries; replaced in tests so they don't really sleep. */
    @FunctionalInterface
    interface Sleeper {
        void sleep(Duration duration) throws InterruptedException;
    }

    private final String apiKey;
    private final String baseUrl;
    private final Duration timeout;
    private final int maxRetries;
    private final HttpClient http;
    private final Sleeper sleeper;

    private LittleVoice(Builder b) {
        String key = b.apiKeySet ? b.apiKey : System.getenv("LITTLEVOICE_API_KEY");
        this.apiKey = key == null || key.isBlank() ? null : key.trim();
        String url = b.baseUrl;
        if (url == null || url.isBlank()) {
            url = System.getenv("LITTLEVOICE_BASE_URL");
        }
        if (url == null || url.isBlank()) {
            url = DEFAULT_BASE_URL;
        }
        url = url.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        this.baseUrl = url;
        this.timeout = b.timeout;
        this.maxRetries = b.maxRetries;
        this.http = b.httpClient != null
                ? b.httpClient
                : HttpClient.newBuilder().connectTimeout(b.timeout).followRedirects(HttpClient.Redirect.NORMAL).build();
        this.sleeper = b.sleeper;
    }

    /** @return a new builder */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * The API key this client sends: the builder's {@code apiKey}, else the
     * {@code LITTLEVOICE_API_KEY} environment variable. Keep it out of logs.
     *
     * @return the key, or empty when the client sends none
     */
    public Optional<String> apiKey() {
        return Optional.ofNullable(apiKey);
    }

    /** @return the base URL in use, without a trailing slash */
    public String baseUrl() {
        return baseUrl;
    }

    // ---- endpoints ------------------------------------------------------------------------

    /**
     * {@code GET /healthz}. Returns the body for HTTP 200 and also for 503 (model loading or failed;
     * see {@link Health#status()}).
     *
     * @return server health
     */
    public Health health() {
        return send("GET", "/healthz", null, null, Health.class, true);
    }

    /**
     * {@code POST /v1/warmup?source=sdk}. Starts the word model (used by read, transcribe and
     * explain) so the first of those calls doesn't wait for a cold start. Returns at once; needs
     * no API key and uses no minutes. Call it when a user is about to record.
     *
     * <p>Throws {@link RateLimitException} (429) at once, without retrying, when one address asks too often, and
     * {@link ApiException} (404) when warm-ups are turned off on that server.
     *
     * @return the warm-up status: see {@link WarmupStatuses}
     */
    public WarmupResult warmup() {
        // A 429 here asks to wait up to an hour, so it is thrown at once rather than retried.
        return send("POST", "/v1/warmup?source=sdk", null, null, WarmupResult.class, false, Retry.NO_429);
    }

    /**
     * {@code POST /v1/phonemes}: the IPA the model heard, with symbol timings.
     *
     * @param request the request
     * @return the result
     */
    public PhonemesResult phonemes(PhonemesRequest request) {
        Objects.requireNonNull(request, "request");
        Multipart form = new Multipart().file("audio", resolve(request.audio));
        return post("/v1/phonemes", form, PhonemesResult.class);
    }

    /**
     * {@code POST /v1/phonemes} for a file path, or an http(s) URL.
     *
     * @param audio a file path, or a URL starting with {@code http://} or {@code https://}
     * @return the result
     */
    public PhonemesResult phonemes(String audio) {
        return phonemes(PhonemesRequest.builder().audio(audio).build());
    }

    /**
     * {@code POST /v1/phonemes} for an audio file.
     *
     * @param audio the audio file
     * @return the result
     */
    public PhonemesResult phonemes(Path audio) {
        return phonemes(PhonemesRequest.builder().audio(audio).build());
    }

    /**
     * {@code POST /v1/phonemes} for audio bytes.
     *
     * @param audio the audio bytes
     * @return the result
     */
    public PhonemesResult phonemes(byte[] audio) {
        return phonemes(PhonemesRequest.builder().audio(audio).build());
    }

    /**
     * {@code POST /v1/phonemes} for an audio stream (read fully; the caller closes it).
     *
     * @param audio the audio stream
     * @return the result
     */
    public PhonemesResult phonemes(InputStream audio) {
        return phonemes(PhonemesRequest.builder().audio(audio).build());
    }

    /**
     * {@code POST /v1/score}: expected vs heard sounds, per-word results and phone error rate.
     *
     * @param request the request
     * @return the result
     */
    public ScoreResult score(ScoreRequest request) {
        Objects.requireNonNull(request, "request");
        Multipart form = new Multipart()
                .file("audio", resolve(request.audio))
                .field("text", request.text)
                .field("expected_ipa", request.expectedIpa)
                .field("tolerance", request.tolerance)
                .field("mode", request.mode)
                .field("gop_threshold", request.gopThreshold);
        return post("/v1/score", form, ScoreResult.class);
    }

    /**
     * {@code POST /v1/score} for a file path or http(s) URL and the words the child was meant to
     * say, with the server's default options. For scores per word and sound, use
     * {@link ScoreRequest.Builder#scores(boolean)}.
     *
     * @param audio a file path, or a URL starting with {@code http://} or {@code https://}
     * @param text  the words the child was meant to say
     * @return the result
     */
    public ScoreResult score(String audio, String text) {
        return score(ScoreRequest.builder().audio(audio).text(text).build());
    }

    /**
     * {@code POST /v1/score} for an audio file and the words the child was meant to say.
     *
     * @param audio the audio file
     * @param text  the words the child was meant to say
     * @return the result
     */
    public ScoreResult score(Path audio, String text) {
        return score(ScoreRequest.builder().audio(audio).text(text).build());
    }

    /**
     * {@code POST /v1/score} for audio bytes and the words the child was meant to say.
     *
     * @param audio the audio bytes
     * @param text  the words the child was meant to say
     * @return the result
     */
    public ScoreResult score(byte[] audio, String text) {
        return score(ScoreRequest.builder().audio(audio).text(text).build());
    }

    /**
     * {@code POST /v1/read}: a passage reading with per-word results, accuracy and words correct per minute.
     *
     * @param request the request
     * @return the result
     */
    public ReadResult read(ReadRequest request) {
        Objects.requireNonNull(request, "request");
        Multipart form = new Multipart()
                .file("audio", resolve(request.audio))
                .field("passage", request.passage)
                .field("misread_threshold", request.misreadThreshold);
        return post("/v1/read", form, ReadResult.class);
    }

    /**
     * {@code POST /v1/read} for a file path or http(s) URL and the passage the child read.
     *
     * @param audio   a file path, or a URL starting with {@code http://} or {@code https://}
     * @param passage the passage the child read
     * @return the result
     */
    public ReadResult read(String audio, String passage) {
        return read(ReadRequest.builder().audio(audio).passage(passage).build());
    }

    /**
     * {@code POST /v1/read} for an audio file and the passage the child read.
     *
     * @param audio   the audio file
     * @param passage the passage the child read
     * @return the result
     */
    public ReadResult read(Path audio, String passage) {
        return read(ReadRequest.builder().audio(audio).passage(passage).build());
    }

    /**
     * {@code POST /v1/read} for audio bytes and the passage the child read.
     *
     * @param audio   the audio bytes
     * @param passage the passage the child read
     * @return the result
     */
    public ReadResult read(byte[] audio, String passage) {
        return read(ReadRequest.builder().audio(audio).passage(passage).build());
    }

    /**
     * {@code POST /v1/explain}: a child explaining their thinking. Returns their exact words with
     * timings, pauses, fillers, self-corrections, key terms and word confidence: features, not scores.
     *
     * @param request the request
     * @return the result
     */
    public ExplainResult explain(ExplainRequest request) {
        Objects.requireNonNull(request, "request");
        Multipart form = new Multipart()
                .file("audio", resolve(request.audio))
                .field("prompt", request.prompt)
                .field("key_terms", keyTermsJson(request.keyTerms))
                .field("pause_threshold_ms", request.pauseThresholdMs)
                .field("count_like_as_filler", request.countLikeAsFiller);
        return post("/v1/explain", form, ExplainResult.class);
    }

    /** Key terms as one JSON list, which the server never splits, so a term may contain a comma; null for none. */
    static String keyTermsJson(java.util.List<String> terms) {
        if (terms == null || terms.isEmpty()) {
            return null;
        }
        try {
            return Json.MAPPER.writeValueAsString(terms);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("could not encode key terms", e);
        }
    }

    /**
     * {@code POST /v1/explain} for a file path or http(s) URL, with no prompt or key terms.
     *
     * @param audio a file path, or a URL starting with {@code http://} or {@code https://}
     * @return the result
     */
    public ExplainResult explain(String audio) {
        return explain(ExplainRequest.builder().audio(audio).build());
    }

    /**
     * {@code POST /v1/explain} for an audio file, with no prompt or key terms.
     *
     * @param audio the audio file
     * @return the result
     */
    public ExplainResult explain(Path audio) {
        return explain(ExplainRequest.builder().audio(audio).build());
    }

    /**
     * {@code POST /v1/explain} for audio bytes, with no prompt or key terms.
     *
     * @param audio the audio bytes
     * @return the result
     */
    public ExplainResult explain(byte[] audio) {
        return explain(ExplainRequest.builder().audio(audio).build());
    }

    /**
     * {@code POST /v1/explain} for an audio stream (read fully; the caller closes it), with no
     * prompt or key terms.
     *
     * @param audio the audio stream
     * @return the result
     */
    public ExplainResult explain(InputStream audio) {
        return explain(ExplainRequest.builder().audio(audio).build());
    }

    /**
     * {@code POST /v1/transcribe}: a word transcript with chunk boundaries.
     *
     * @param request the request
     * @return the result
     */
    public TranscribeResult transcribe(TranscribeRequest request) {
        Objects.requireNonNull(request, "request");
        Multipart form = new Multipart().file("audio", resolve(request.audio));
        return post("/v1/transcribe", form, TranscribeResult.class);
    }

    /**
     * {@code POST /v1/transcribe} for a file path, or an http(s) URL.
     *
     * @param audio a file path, or a URL starting with {@code http://} or {@code https://}
     * @return the result
     */
    public TranscribeResult transcribe(String audio) {
        return transcribe(TranscribeRequest.builder().audio(audio).build());
    }

    /**
     * {@code POST /v1/transcribe} for an audio file.
     *
     * @param audio the audio file
     * @return the result
     */
    public TranscribeResult transcribe(Path audio) {
        return transcribe(TranscribeRequest.builder().audio(audio).build());
    }

    /**
     * {@code POST /v1/transcribe} for audio bytes.
     *
     * @param audio the audio bytes
     * @return the result
     */
    public TranscribeResult transcribe(byte[] audio) {
        return transcribe(TranscribeRequest.builder().audio(audio).build());
    }

    /**
     * {@code POST /v1/transcribe} for an audio stream (read fully; the caller closes it).
     *
     * @param audio the audio stream
     * @return the result
     */
    public TranscribeResult transcribe(InputStream audio) {
        return transcribe(TranscribeRequest.builder().audio(audio).build());
    }

    /**
     * {@code GET /v1/g2p}: the expected IPA for some text, in the form the scorer compares.
     *
     * @param text the words to convert (non-empty)
     * @return the result
     * @throws IllegalArgumentException if text is null or empty
     */
    public G2PResult g2p(String text) {
        if (text == null || text.isEmpty()) {
            throw new IllegalArgumentException("g2p needs non-empty text");
        }
        String query = "?text=" + URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
        return send("GET", "/v1/g2p" + query, null, null, G2PResult.class, false);
    }

    // ---- buying minutes ---------------------------------------------------------------------

    /**
     * {@code GET /v1/pricing}. Public prices: the packs on sale, their rates and the free minutes.
     * Needs no API key.
     *
     * @return the prices
     */
    public PricingResult pricing() {
        return send("GET", "/v1/pricing", null, null, PricingResult.class, false);
    }

    /**
     * {@code GET /v1/offers}. Your account's private custom offers that can be bought now.
     *
     * @return the open offers
     */
    public OffersResult offers() {
        return send("GET", "/v1/offers", null, null, OffersResult.class, false);
    }

    /**
     * {@code GET /v1/purchases}. Your recent purchases, newest first, and their state.
     *
     * @return the purchases (up to 20)
     */
    public PurchasesResult purchases() {
        return send("GET", "/v1/purchases", null, null, PurchasesResult.class, false);
    }

    /**
     * {@code POST /v1/checkout}. Starts a checkout for one pack (a code from {@link #pricing()}) or
     * one of your custom offers (an id from {@link #offers()}). Open
     * {@link CheckoutResult#checkoutUrl()} in a browser to pay; the minutes are added once payment
     * clears (see {@link #purchases()}). Never retried, so a failure can't open a second checkout.
     *
     * <pre>{@code
     * CheckoutResult c = lv.checkout(CheckoutRequest.pack("starter"));
     * // open c.checkoutUrl() in a browser
     * }</pre>
     *
     * <p>Throws {@link ApiException} with code {@code unknown_pack} or {@code unknown_offer} (404),
     * or {@code billing_unavailable} (503) when buying minutes isn't available: see {@link ErrorCodes}.
     *
     * @param request the pack or offer to buy
     * @return the checkout, with the URL to pay at
     */
    public CheckoutResult checkout(CheckoutRequest request) {
        Objects.requireNonNull(request, "request");
        java.util.Map<String, String> fields = request.pack != null
                ? java.util.Map.of("pack", request.pack)
                : java.util.Map.of("offer", request.offer);
        byte[] body;
        try {
            body = Json.MAPPER.writeValueAsBytes(fields);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("could not encode the checkout request", e);
        }
        // Never retried, for any error: a retry could open a second checkout session.
        return send("POST", "/v1/checkout", body, "application/json", CheckoutResult.class, false, Retry.NONE);
    }

    // ---- audio from a URL -------------------------------------------------------------------

    /** The largest audio download accepted, in bytes (50 MB). */
    static final long MAX_DOWNLOAD_BYTES = 50L * 1024 * 1024;
    private static final int MAX_DOWNLOAD_REDIRECTS = 10;

    /** The audio with its bytes: downloads a URL once, so retries resend the same bytes. */
    private Audio resolve(Audio audio) {
        if (audio.url == null) {
            return audio;
        }
        return Audio.downloaded(download(audio.url), audio.filename, audio.url);
    }

    /**
     * Downloads audio with the client's HTTP client and timeout, no retries, following redirects.
     * Sends none of the client's headers (no API key, no Little Voice User-Agent) to the URL's host.
     */
    private byte[] download(URI url) {
        String shown = withoutQuery(url);
        URI current = url;
        for (int hop = 0; ; hop++) {
            HttpRequest request = HttpRequest.newBuilder(current).timeout(timeout).GET().build();
            HttpResponse<InputStream> response;
            try {
                response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
            } catch (HttpTimeoutException e) {
                throw new ApiTimeoutException("Could not download audio from " + shown + ": timed out after "
                        + timeout.toMillis() + " ms", e);
            } catch (IOException e) {
                throw new ApiConnectionException("Could not download audio from " + shown + ": " + describeCause(e), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ApiConnectionException("Interrupted downloading audio from " + shown, e);
            }
            int status = response.statusCode();
            try (InputStream body = response.body()) {
                if (status >= 300 && status < 400 && response.headers().firstValue("Location").isPresent()) {
                    // The HttpClient follows most redirects itself; this covers one built without that.
                    if (hop >= MAX_DOWNLOAD_REDIRECTS) {
                        throw new LittleVoiceException("Could not download audio from " + shown + ": too many redirects", null);
                    }
                    current = Audio.checkUrl(current.resolve(response.headers().firstValue("Location").get()));
                    continue;
                }
                if (status < 200 || status >= 300) {
                    throw new LittleVoiceException("Could not download audio from " + shown + ": HTTP " + status, null);
                }
                long length = response.headers().firstValueAsLong("Content-Length").orElse(-1);
                if (length > MAX_DOWNLOAD_BYTES) {
                    throw tooLarge(shown);
                }
                byte[] bytes = body.readNBytes((int) MAX_DOWNLOAD_BYTES + 1);
                if (bytes.length > MAX_DOWNLOAD_BYTES) {
                    throw tooLarge(shown);
                }
                return bytes;
            } catch (IllegalArgumentException e) {
                throw new LittleVoiceException("Could not download audio from " + shown + ": bad redirect: "
                        + e.getMessage(), e);
            } catch (IOException e) {
                throw new ApiConnectionException("Could not download audio from " + shown + ": " + describeCause(e), e);
            }
        }
    }

    private static LittleVoiceException tooLarge(String shown) {
        return new LittleVoiceException("Could not download audio from " + shown + ": larger than 50 MB", null);
    }

    /** The URL without its query or fragment, which may hold a signed token. */
    static String withoutQuery(URI url) {
        String s = url.toString();
        int cut = s.length();
        for (char c : new char[] {'?', '#'}) {
            int i = s.indexOf(c);
            if (i >= 0 && i < cut) {
                cut = i;
            }
        }
        return s.substring(0, cut);
    }

    // ---- transport ------------------------------------------------------------------------

    private <T> T post(String path, Multipart form, Class<T> type) {
        byte[] body = form.finish();
        return send("POST", path, body, form.contentType(), type, false);
    }

    /** Which failures a call retries. */
    enum Retry {
        /** The normal policy: connection errors, timeouts, 408/502/503/504 and 429 rate_limited/too_many_concurrent. */
        ALL,
        /** As {@link #ALL}, but a 429 is thrown at once. */
        NO_429,
        /** Nothing: every failure is thrown at once. */
        NONE
    }

    private <T> T send(String method, String path, byte[] body, String contentType, Class<T> type, boolean health) {
        return send(method, path, body, contentType, type, health, Retry.ALL);
    }

    private <T> T send(String method, String path, byte[] body, String contentType, Class<T> type, boolean health,
            Retry retry) {
        URI uri = URI.create(baseUrl + path);
        for (int attempt = 0; ; attempt++) {
            HttpRequest.Builder rb = HttpRequest.newBuilder(uri)
                    .timeout(timeout)
                    .header("Accept", "application/json")
                    .header("User-Agent", USER_AGENT);
            if (apiKey != null) {
                rb.header("Authorization", "Bearer " + apiKey);
            }
            if (body != null) {
                rb.header("Content-Type", contentType).method(method, HttpRequest.BodyPublishers.ofByteArray(body));
            } else {
                rb.method(method, HttpRequest.BodyPublishers.noBody());
            }

            LittleVoiceException error;
            Double retryAfter = null;
            boolean retryable;
            try {
                HttpResponse<String> response = http.send(rb.build(),
                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                int status = response.statusCode();
                String text = response.body() == null ? "" : response.body();
                if (status >= 200 && status < 300) {
                    return parse(text, type, status);
                }
                if (health && status == 503) {
                    Optional<JsonNode> tree = tryParse(text);
                    if (tree.isPresent() && tree.get().path("status").isTextual()) {
                        return bind(tree.get(), type, status);
                    }
                }
                retryAfter = parseRetryAfter(response.headers().firstValue("Retry-After").orElse(null));
                ApiException apiError = apiError(status, text, retryAfter, apiKey != null);
                error = apiError;
                retryable = shouldRetry(apiError) && (retry == Retry.ALL || retry == Retry.NO_429 && status != 429);
            } catch (HttpTimeoutException e) {
                error = new ApiTimeoutException("Request timed out after " + timeout.toMillis() + " ms: "
                        + method + " " + target(path), e);
                retryable = true;
            } catch (IOException e) {
                error = new ApiConnectionException(
                        "Connection error: " + method + " " + target(path) + ": " + describeCause(e), e);
                retryable = true;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ApiConnectionException("Interrupted: " + method + " " + target(path), e);
            }

            if (!retryable || retry == Retry.NONE || attempt >= maxRetries) {
                throw error;
            }
            try {
                sleeper.sleep(retryDelay(attempt, retryAfter));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw error;
            }
        }
    }

    private static <T> T parse(String text, Class<T> type, int status) {
        JsonNode tree;
        try {
            tree = Json.parse(text);
        } catch (IOException e) {
            throw new LittleVoiceException("Could not parse the response (HTTP " + status + ") as JSON: "
                    + truncate(text), e);
        }
        return bind(tree, type, status);
    }

    private static <T> T bind(JsonNode tree, Class<T> type, int status) {
        try {
            return Json.bind(tree, type);
        } catch (IOException e) {
            throw new LittleVoiceException("Could not read the response (HTTP " + status + ") as "
                    + type.getSimpleName() + ": " + e.getMessage(), e);
        }
    }

    private static Optional<JsonNode> tryParse(String text) {
        try {
            JsonNode tree = Json.parse(text);
            return tree == null || tree.isMissingNode() ? Optional.empty() : Optional.of(tree);
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /** Where to get a key: added to a 401 when the client sent none. */
    static final String SIGNUP_URL = "https://littlevoicelabs.com/signup";
    static final String NO_KEY_HINT = "No API key was sent: set apiKey on the builder or LITTLEVOICE_API_KEY. "
            + "Get a key at " + SIGNUP_URL
            + " (30 free minutes; sign up with a work email, then create a key on your dashboard).";

    static ApiException apiError(int status, String text, Double retryAfter) {
        return apiError(status, text, retryAfter, true);
    }

    static ApiException apiError(int status, String text, Double retryAfter, boolean hasKey) {
        JsonNode tree = tryParse(text).orElse(null);
        JsonNode err = tree != null && tree.isObject() ? tree.get("error") : null;
        String code;
        String message;
        String docsUrl = null;
        String buyUrl = null;
        Usage usage = null;
        if (err != null && err.isObject()) {
            code = err.path("code").isTextual() ? err.get("code").asText() : ErrorCodes.HTTP_ERROR;
            message = err.path("message").isTextual() ? err.get("message").asText() : "HTTP " + status;
            docsUrl = err.path("docs_url").isTextual() ? err.get("docs_url").asText() : null;
            buyUrl = err.path("buy_url").isTextual() ? err.get("buy_url").asText() : null;
            JsonNode u = tree.get("usage");
            if (u != null && u.isObject()) {
                try {
                    usage = Json.MAPPER.treeToValue(u, Usage.class);
                } catch (IOException ignored) {
                    // a malformed usage block never hides the error itself
                }
            }
        } else {
            code = ErrorCodes.HTTP_ERROR;
            String snippet = truncate(text);
            message = "HTTP " + status + (snippet.isBlank() ? "" : ": " + snippet);
        }
        if (status == 401 && !hasKey) {
            message = message + " " + NO_KEY_HINT;
        }
        switch (status) {
            case 401:
                return new AuthenticationException(status, code, message, docsUrl, buyUrl, retryAfter, usage, text, tree);
            case 402:
                return new InsufficientMinutesException(status, code, message, docsUrl, buyUrl, retryAfter, usage, text, tree);
            case 403:
                return new PermissionDeniedException(status, code, message, docsUrl, buyUrl, retryAfter, usage, text, tree);
            case 429:
                return new RateLimitException(status, code, message, docsUrl, buyUrl, retryAfter, usage, text, tree);
            default:
                return new ApiException(status, code, message, docsUrl, buyUrl, retryAfter, usage, text, tree);
        }
    }

    static boolean shouldRetry(ApiException e) {
        switch (e.getStatus()) {
            case 408:
            case 502:
            case 503:
            case 504:
                return true;
            case 429:
                return ErrorCodes.RATE_LIMITED.equals(e.getCode()) || ErrorCodes.TOO_MANY_CONCURRENT.equals(e.getCode());
            default:
                return false;
        }
    }

    static Double parseRetryAfter(String header) {
        if (header == null) {
            return null;
        }
        try {
            double seconds = Double.parseDouble(header.trim());
            return Double.isFinite(seconds) && seconds >= 0 ? seconds : null;
        } catch (NumberFormatException e) {
            return null; // HTTP-date form: fall back to backoff
        }
    }

    static Duration retryDelay(int attempt, Double retryAfter) {
        double seconds;
        if (retryAfter != null) {
            seconds = Math.min(retryAfter, MAX_RETRY_AFTER_SECONDS);
        } else {
            seconds = Math.min(0.5 * Math.pow(2, attempt), 8) * ThreadLocalRandom.current().nextDouble(0.75, 1.25);
        }
        return Duration.ofNanos((long) (seconds * 1_000_000_000L));
    }

    private static String truncate(String text) {
        return text.length() <= 200 ? text : text.substring(0, 200);
    }

    /** The URL a request went to, without its query string (which may hold the caller's text). */
    private String target(String path) {
        int query = path.indexOf('?');
        return baseUrl + (query < 0 ? path : path.substring(0, query));
    }

    /**
     * A readable reason for a failed connection. The JDK often throws exceptions with no message
     * (a refused connection is a bare {@code ConnectException}), so this walks the cause chain for
     * the first real message and names the common cases itself.
     */
    static String describeCause(Throwable error) {
        // A known cause anywhere in the chain says the most. Java's HttpClient wraps both a
        // refused connection and an unknown host in message-less ConnectExceptions; only the
        // innermost cause tells them apart, so look for an unknown host before anything else.
        for (Throwable t = error; t != null; t = next(t)) {
            if (t instanceof java.net.UnknownHostException
                    || t instanceof java.nio.channels.UnresolvedAddressException) {
                String message = ownMessage(t);
                return "unknown host" + (message == null ? "" : " " + message);
            }
        }
        for (Throwable t = error; t != null; t = next(t)) {
            String message = ownMessage(t);
            if (t instanceof javax.net.ssl.SSLException) {
                return "TLS error" + (message == null ? "" : ": " + message);
            }
            if (t instanceof java.net.ConnectException) {
                return message == null ? "connection refused" : message;
            }
        }
        // Otherwise the first real message, else the innermost exception's name.
        Throwable last = error;
        for (Throwable t = error; t != null; t = next(t)) {
            String message = ownMessage(t);
            if (message != null) {
                return message;
            }
            last = t;
        }
        return last.getClass().getSimpleName();
    }

    private static Throwable next(Throwable t) {
        Throwable cause = t.getCause();
        return cause == t ? null : cause;
    }

    /** The exception's message, or null when it is blank or only repeats its cause. */
    private static String ownMessage(Throwable t) {
        String message = t.getMessage();
        if (message == null || message.isBlank()) {
            return null;
        }
        Throwable cause = t.getCause();
        return cause != null && message.equals(cause.toString()) ? null : message;
    }

    // ---- builder --------------------------------------------------------------------------

    /** Configures a {@link LittleVoice} client. */
    public static final class Builder {
        private String apiKey;
        private boolean apiKeySet;
        private String baseUrl;
        private Duration timeout = DEFAULT_TIMEOUT;
        private int maxRetries = DEFAULT_MAX_RETRIES;
        private HttpClient httpClient;
        private Sleeper sleeper = d -> Thread.sleep(d.toMillis());

        private Builder() {}

        /**
         * The API key, sent as {@code Authorization: Bearer <key>}. Defaults to the
         * {@code LITTLEVOICE_API_KEY} environment variable. Null or blank sends no key (a local
         * server runs keyless).
         *
         * @param apiKey the API key
         * @return this builder
         */
        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            this.apiKeySet = true;
            return this;
        }

        /**
         * The API base URL. Defaults to {@code LITTLEVOICE_BASE_URL}, else
         * {@value LittleVoice#DEFAULT_BASE_URL}. A trailing slash is removed.
         *
         * @param baseUrl the base URL, e.g. {@code http://127.0.0.1:8080} for a local server
         * @return this builder
         */
        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        /**
         * The timeout for each attempt (default 300 seconds).
         *
         * @param timeout the per-attempt timeout
         * @return this builder
         */
        public Builder timeout(Duration timeout) {
            Objects.requireNonNull(timeout, "timeout");
            if (timeout.isZero() || timeout.isNegative()) {
                throw new IllegalArgumentException("timeout must be positive");
            }
            this.timeout = timeout;
            return this;
        }

        /**
         * Retries after the first attempt (default 2, so up to 3 attempts). 0 disables retries.
         *
         * @param maxRetries retries, 0 or more
         * @return this builder
         */
        public Builder maxRetries(int maxRetries) {
            if (maxRetries < 0) {
                throw new IllegalArgumentException("maxRetries must be 0 or more");
            }
            this.maxRetries = maxRetries;
            return this;
        }

        /**
         * Use this {@link HttpClient} instead of the default one (for proxies, custom TLS or tests).
         *
         * @param httpClient the client
         * @return this builder
         */
        public Builder httpClient(HttpClient httpClient) {
            this.httpClient = httpClient;
            return this;
        }

        Builder sleeper(Sleeper sleeper) {
            this.sleeper = Objects.requireNonNull(sleeper, "sleeper");
            return this;
        }

        /** @return the client */
        public LittleVoice build() {
            return new LittleVoice(this);
        }
    }
}
