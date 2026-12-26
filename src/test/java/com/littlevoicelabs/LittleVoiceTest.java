package com.littlevoicelabs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LittleVoiceTest {
    private static final byte[] AUDIO = "RIFF....WAVEfake".getBytes(StandardCharsets.ISO_8859_1);

    private FakeServer server;
    private final List<Duration> sleeps = new ArrayList<>();

    @BeforeEach
    void start() throws IOException {
        server = new FakeServer();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    private LittleVoice.Builder client() {
        return LittleVoice.builder().apiKey("lv_test_123").baseUrl(server.url() + "/").sleeper(sleeps::add);
    }

    private static ScoreRequest shipRequest() {
        return ScoreRequest.builder().audio(AUDIO).text("ship").build();
    }

    // ---- headers and request shape -------------------------------------------------------------

    @Test
    void sendsAuthAcceptAndUserAgent() {
        server.reply(200, Fixtures.SCORE_MINIMAL);
        client().build().score(shipRequest());
        FakeServer.Recorded r = server.last();
        assertEquals("POST", r.method());
        assertEquals("/v1/score", r.path());
        assertEquals("Bearer lv_test_123", r.header("Authorization"));
        assertEquals("application/json", r.header("Accept"));
        assertEquals("littlevoice-java/0.1.0", r.header("User-Agent"));
        assertTrue(r.header("Content-Type").startsWith("multipart/form-data; boundary="));
    }

    @Test
    void noKeySendsNoAuthorization() {
        server.reply(200, Fixtures.HEALTH_OK);
        LittleVoice.builder().apiKey(null).baseUrl(server.url()).build().health();
        assertNull(server.last().header("Authorization"));
    }

    @Test
    void apiKeyAccessor() {
        assertEquals(java.util.Optional.of("lv_test_abc"),
                LittleVoice.builder().apiKey("lv_test_abc").build().apiKey());
        assertEquals(java.util.Optional.of("lv_test_abc"),
                LittleVoice.builder().apiKey("  lv_test_abc \n").build().apiKey());
        // An explicit null or blank key means no key, even if LITTLEVOICE_API_KEY is set.
        assertTrue(LittleVoice.builder().apiKey(null).build().apiKey().isEmpty());
        assertTrue(LittleVoice.builder().apiKey("   ").build().apiKey().isEmpty());
    }

    @Test
    void trailingSlashStripped() {
        assertEquals(server.url(), client().build().baseUrl());
    }

    @Test
    void scoreSendsOnlyGivenFields(@TempDir Path dir) throws IOException {
        Path wav = dir.resolve("ship.wav");
        Files.write(wav, AUDIO);
        server.reply(200, Fixtures.SCORE_GOP).reply(200, Fixtures.SCORE_MINIMAL);
        LittleVoice lv = client().build();

        lv.score(ScoreRequest.builder().audio(wav).text("ship").tolerance(1).mode("gop").gopThreshold(50.0).build());
        FakeServer.Recorded r = server.last();
        assertEquals("ship", r.field("text"));
        assertEquals("1", r.field("tolerance"));
        assertEquals("gop", r.field("mode"));
        assertEquals("50", r.field("gop_threshold"));
        assertNull(r.field("expected_ipa"));
        assertTrue(r.bodyText().contains("name=\"audio\"; filename=\"ship.wav\"\r\nContent-Type: application/octet-stream\r\n\r\nRIFF....WAVEfake\r\n"));

        lv.score(ScoreRequest.builder().audio(AUDIO).expectedIpa("ʃ ɪ p").gopThreshold(0.5).build());
        r = server.last();
        assertEquals("ʃ ɪ p", r.field("expected_ipa"));
        assertEquals("0.5", r.field("gop_threshold"));
        assertNull(r.field("text"));
        assertNull(r.field("tolerance"));
        assertNull(r.field("mode"));
        assertTrue(r.bodyText().contains("filename=\"audio\""));
    }

    @Test
    void uploadNameIsTheLastPartOfThePath() {
        assertEquals("clip.wav", Audio.uploadName("/home/me/students/jane/clip.wav", null));
        assertEquals("clip.wav", Audio.uploadName("C:\\Users\\me\\clip.wav", null));
        assertEquals("clip.wav", Audio.uploadName("clip.wav", "own.wav"));
        assertEquals("own.wav", Audio.uploadName(null, "own.wav"));
        assertEquals("own.wav", Audio.uploadName("  ", "own.wav"));
        assertEquals("audio", Audio.uploadName(null, null));
        assertEquals("audio", Audio.uploadName("/tmp/dir/", null));
    }

    @Test
    void filenameOverridesAndNeverSendsDirectories(@TempDir Path dir) throws IOException {
        Path wav = dir.resolve("ship.wav");
        Files.write(wav, AUDIO);
        server.reply(200, Fixtures.SCORE_MINIMAL).reply(200, Fixtures.PHONEMES).reply(200, Fixtures.READ);
        LittleVoice lv = client().build();

        lv.score(ScoreRequest.builder().audio(wav).filename("renamed.wav").text("ship").build());
        assertTrue(server.last().bodyText().contains("filename=\"renamed.wav\""));

        lv.phonemes(PhonemesRequest.builder().audio(AUDIO, "/home/me/students/jane/clip.wav").build());
        String body = server.last().bodyText();
        assertTrue(body.contains("filename=\"clip.wav\""));
        assertFalse(body.contains("jane"));

        lv.read(ReadRequest.builder().audio(new ByteArrayInputStream(AUDIO)).filename("C:\\rec\\take1.webm")
                .passage("Sam has a dog.").build());
        assertTrue(server.last().bodyText().contains("filename=\"take1.webm\""));
    }

    @Test
    void readSendsPassageAndThreshold() {
        server.reply(200, Fixtures.READ).reply(200, Fixtures.READ);
        LittleVoice lv = client().build();
        lv.read(ReadRequest.builder().audio(new ByteArrayInputStream(AUDIO), "reading.webm").passage("Sam has a dog.").build());
        FakeServer.Recorded r = server.last();
        assertEquals("/v1/read", r.path());
        assertEquals("Sam has a dog.", r.field("passage"));
        assertNull(r.field("misread_threshold"));
        assertTrue(r.bodyText().contains("filename=\"reading.webm\""));

        lv.read(ReadRequest.builder().audio(AUDIO).passage("Sam has a dog.").misreadThreshold(40).build());
        assertEquals("40", server.last().field("misread_threshold"));
    }

    @Test
    void explainSendsAllFieldsWithKeyTermsAsJson() {
        server.reply(200, Fixtures.EXPLAIN);
        client().build().explain(ExplainRequest.builder()
                .audio(AUDIO, "explanation.webm")
                .prompt("How did you solve 23 + 18?")
                .keyTerms(List.of("tens", "regroup", "carry the one"))
                .pauseThresholdMs(900)
                .countLikeAsFiller(true)
                .build());
        FakeServer.Recorded r = server.last();
        assertEquals("POST", r.method());
        assertEquals("/v1/explain", r.path());
        assertEquals("Bearer lv_test_123", r.header("Authorization"));
        assertTrue(r.header("Content-Type").startsWith("multipart/form-data; boundary="));
        assertTrue(r.bodyText().contains("name=\"audio\"; filename=\"explanation.webm\""));
        assertEquals("How did you solve 23 + 18?", r.field("prompt"));
        assertEquals(List.of("[\"tens\",\"regroup\",\"carry the one\"]"), r.fields("key_terms"));
        assertEquals("900", r.field("pause_threshold_ms"));
        assertEquals("true", r.field("count_like_as_filler"));
    }

    @Test
    void explainOmitsUnsetFields() {
        server.reply(200, Fixtures.EXPLAIN).reply(200, Fixtures.EXPLAIN).reply(200, Fixtures.EXPLAIN);
        LittleVoice lv = client().build();
        lv.explain(AUDIO);
        FakeServer.Recorded r = server.last();
        assertEquals("/v1/explain", r.path());
        assertTrue(r.bodyText().contains("name=\"audio\"; filename=\"audio\""));
        assertNull(r.field("prompt"));
        assertTrue(r.fields("key_terms").isEmpty());
        assertNull(r.field("pause_threshold_ms"));
        assertNull(r.field("count_like_as_filler"));

        lv.explain(ExplainRequest.builder().audio(AUDIO).countLikeAsFiller(false).keyTerms(List.of()).build());
        assertEquals("false", server.last().field("count_like_as_filler"));
        assertTrue(server.last().fields("key_terms").isEmpty());

        lv.explain(ExplainRequest.builder().audio(AUDIO).keyTerms("tens, ones").build());
        assertEquals(List.of("[\"tens, ones\"]"), server.last().fields("key_terms"));
        assertNull(server.last().field("count_like_as_filler"));
    }

    @Test
    void explainValidation() {
        assertThrows(IllegalArgumentException.class, () -> ExplainRequest.builder().build());
        assertThrows(IllegalArgumentException.class, () -> ExplainRequest.builder().audio(AUDIO).pauseThresholdMs(199).build());
        assertThrows(IllegalArgumentException.class, () -> ExplainRequest.builder().audio(AUDIO).pauseThresholdMs(5001).build());
        assertThrows(NullPointerException.class,
                () -> ExplainRequest.builder().audio(AUDIO).keyTerms(java.util.Arrays.asList("tens", null)));
        ExplainRequest.builder().audio(AUDIO).pauseThresholdMs(200).build();
        ExplainRequest.builder().audio(AUDIO).pauseThresholdMs(5000).build();
        assertEquals(0, server.count());
    }

    @Test
    void explainKeyTermsAreCopied() {
        server.reply(200, Fixtures.EXPLAIN);
        List<String> terms = new ArrayList<>(List.of("tens"));
        ExplainRequest.Builder b = ExplainRequest.builder().audio(AUDIO).keyTerms(terms);
        terms.add("later");
        ExplainRequest request = b.build();
        terms.add("after build");
        client().build().explain(request);
        assertEquals(List.of("[\"tens\"]"), server.last().fields("key_terms"));
    }

    @Test
    void phonemesAndTranscribeOverloads() {
        server.reply(200, Fixtures.PHONEMES).reply(200, Fixtures.TRANSCRIBE);
        LittleVoice lv = client().build();
        PhonemesResult p = lv.phonemes(AUDIO);
        assertEquals("/v1/phonemes", server.last().path());
        assertEquals("ʃ ɪ p", p.heardIpa());
        assertEquals(0.1, p.symbols().get(0).start());
        assertNull(p.usage());

        TranscribeResult t = lv.transcribe(new ByteArrayInputStream(AUDIO));
        assertEquals("/v1/transcribe", server.last().path());
        assertEquals("Sam has a big dog", t.text());
        assertTrue(t.chunks().get(0).forcedCut());
        assertEquals(21.5, t.audioQuality().snrDb());
        assertEquals(1.2, t.gpuSeconds());
    }

    @Test
    void g2pEncodesQuery() {
        server.reply(200, Fixtures.G2P);
        G2PResult g = client().build().g2p("ship red & café");
        FakeServer.Recorded r = server.last();
        assertEquals("GET", r.method());
        assertEquals("/v1/g2p", r.path());
        assertEquals("text=ship%20red%20%26%20caf%C3%A9", r.rawQuery());
        assertEquals("ʃ ɪ p ɹ ɛ d", g.expectedIpa());
        assertEquals(List.of("ʃ ɪ p"), g.words().get(0).ipa());
        assertThrows(IllegalArgumentException.class, () -> client().build().g2p(""));
    }

    // ---- argument validation -----------------------------------------------------------------

    @Test
    void scoreValidation() {
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).build());
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).text("  ").build());
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).text("ship").tolerance(-1).build());
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).text("ship").gopThreshold(0).build());
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).text("ship").gopThreshold(100.5).build());
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().text("ship").build());
        ScoreRequest.builder().audio(AUDIO).text("ship").gopThreshold(100).build();
        ScoreRequest.builder().audio(AUDIO).expectedIpa("ʃ ɪ p").build();
        assertEquals(0, server.count());
    }

    @Test
    void readValidation() {
        assertThrows(IllegalArgumentException.class, () -> ReadRequest.builder().audio(AUDIO).build());
        assertThrows(IllegalArgumentException.class, () -> ReadRequest.builder().audio(AUDIO).passage("").build());
        assertThrows(IllegalArgumentException.class, () -> ReadRequest.builder().audio(AUDIO).passage("x").misreadThreshold(0).build());
        assertThrows(IllegalArgumentException.class, () -> ReadRequest.builder().audio(AUDIO).passage("x").misreadThreshold(101).build());
    }

    // ---- errors --------------------------------------------------------------------------------

    private <T extends ApiException> T expect(Class<T> type, int status, String body, Map<String, String> headers) {
        server.reply(status, body, headers);
        LittleVoice lv = client().maxRetries(0).build();
        return assertThrows(type, () -> lv.score(shipRequest()));
    }

    @Test
    void authenticationError() {
        AuthenticationException e = expect(AuthenticationException.class, 401,
                Fixtures.error("invalid_api_key", "This API key is not valid.", "\"docs_url\":\"https://littlevoicelabs.com/developers#auth\""),
                Map.of("WWW-Authenticate", "Bearer"));
        assertEquals(401, e.getStatus());
        assertEquals("invalid_api_key", e.getCode());
        assertEquals("This API key is not valid.", e.getMessage());
        assertEquals("https://littlevoicelabs.com/developers#auth", e.getDocsUrl());
        assertNull(e.getUsage());
        assertNotNull(e.getBodyJson());
    }

    @Test
    void insufficientMinutesHasBuyUrlAndUsageAndIsNotRetried() {
        server.reply(402, Fixtures.error("insufficient_minutes", "Not enough minutes.",
                "\"docs_url\":\"https://d\",\"buy_url\":\"https://littlevoicelabs.com/buy\"").replace("}," + Fixtures.META,
                "}," + Fixtures.META + ",\"usage\":" + Fixtures.USAGE));
        LittleVoice lv = client().build(); // retries enabled: must still make one call
        InsufficientMinutesException e = assertThrows(InsufficientMinutesException.class, () -> lv.score(shipRequest()));
        assertEquals(1, server.count());
        assertTrue(sleeps.isEmpty());
        assertEquals("https://littlevoicelabs.com/buy", e.getBuyUrl());
        assertEquals("https://d", e.getDocsUrl());
        assertEquals(98.5, e.getUsage().minutesRemaining());
    }

    @Test
    void permissionDenied() {
        PermissionDeniedException e = expect(PermissionDeniedException.class, 403,
                Fixtures.error("account_suspended", "Suspended.", null), Map.of());
        assertEquals("account_suspended", e.getCode());
    }

    @Test
    void dailyPassageLimitIsNotRetried() {
        server.reply(429, Fixtures.error("daily_passage_limit", "Used today.", null), Map.of("Retry-After", "3600"));
        LittleVoice lv = client().build();
        RateLimitException e = assertThrows(RateLimitException.class,
                () -> lv.read(ReadRequest.builder().audio(AUDIO).passage("Sam").build()));
        assertEquals("daily_passage_limit", e.getCode());
        assertEquals(3600.0, e.getRetryAfter());
        assertEquals(1, server.count());
        assertTrue(sleeps.isEmpty());
    }

    @Test
    void otherStatusesMapToApiException() {
        ApiException e = expect(ApiException.class, 422, Fixtures.error("bad_request", "tolerance: bad", null), Map.of());
        assertEquals(ApiException.class, e.getClass());
        assertEquals("bad_request", e.getCode());

        server.reply(500, Fixtures.error("internal_error", "boom", null));
        LittleVoice lv = client().build();
        ApiException e500 = assertThrows(ApiException.class, () -> lv.score(shipRequest()));
        assertEquals(500, e500.getStatus());
        assertEquals(2, server.count()); // 500 is never retried
    }

    @Test
    void nonJsonErrorBody() {
        String html = "<html><body>" + "x".repeat(300) + "</body></html>";
        ApiException e = expect(ApiException.class, 502, html, Map.of("Content-Type", "text/html"));
        assertEquals("http_error", e.getCode());
        assertEquals("HTTP 502: " + html.substring(0, 200), e.getMessage());
        assertEquals(html, e.getBody());
        assertNull(e.getBodyJson());

        ApiException noError = expect(ApiException.class, 404, "{\"detail\":\"Not Found\"}", Map.of());
        assertEquals("http_error", noError.getCode());
        assertEquals("HTTP 404: {\"detail\":\"Not Found\"}", noError.getMessage());
    }

    // ---- retries -------------------------------------------------------------------------------

    @Test
    void retriesRateLimitedHonouringRetryAfter() {
        server.reply(429, Fixtures.error("rate_limited", "Slow down.", null), Map.of("Retry-After", "7"))
                .reply(429, Fixtures.error("too_many_concurrent", "Wait.", null), Map.of("Retry-After", "120"))
                .reply(200, Fixtures.SCORE_MINIMAL);
        ScoreResult r = client().build().score(shipRequest());
        assertEquals("match", r.mode());
        assertEquals(3, server.count());
        assertEquals(List.of(Duration.ofSeconds(7), Duration.ofSeconds(60)), sleeps);
    }

    @Test
    void retries503WithBackoff() {
        server.reply(503, Fixtures.error("model_loading", "Loading.", null))
                .reply(503, Fixtures.error("model_loading", "Loading.", null))
                .reply(200, Fixtures.SCORE_MINIMAL);
        client().build().score(shipRequest());
        assertEquals(3, server.count());
        assertEquals(2, sleeps.size());
        assertBetween(sleeps.get(0), 0.375, 0.625);
        assertBetween(sleeps.get(1), 0.75, 1.25);
    }

    @Test
    void givesUpAfterMaxRetries() {
        for (int i = 0; i < 3; i++) {
            server.reply(504, "gateway timeout", Map.of("Content-Type", "text/plain"));
        }
        ApiException e = assertThrows(ApiException.class, () -> client().build().score(shipRequest()));
        assertEquals(504, e.getStatus());
        assertEquals(3, server.count());
        assertEquals(2, sleeps.size());
    }

    @Test
    void connectionErrorIsRetriedThenThrown() throws IOException {
        int port;
        try (ServerSocket s = new ServerSocket(0)) {
            port = s.getLocalPort();
        }
        LittleVoice lv = LittleVoice.builder().apiKey("k").baseUrl("http://127.0.0.1:" + port).sleeper(sleeps::add).build();
        ApiConnectionException e = assertThrows(ApiConnectionException.class, lv::health);
        assertFalse(e instanceof ApiTimeoutException);
        assertEquals(2, sleeps.size());
        assertEquals("Connection error: GET http://127.0.0.1:" + port + "/healthz: connection refused", e.getMessage());
    }

    @Test
    void connectionErrorMessageLeavesOutTheQuery() throws IOException {
        int port;
        try (ServerSocket s = new ServerSocket(0)) {
            port = s.getLocalPort();
        }
        LittleVoice lv = LittleVoice.builder().baseUrl("http://127.0.0.1:" + port).maxRetries(0).build();
        ApiConnectionException e = assertThrows(ApiConnectionException.class, () -> lv.g2p("ship red"));
        assertEquals("Connection error: GET http://127.0.0.1:" + port + "/v1/g2p: connection refused", e.getMessage());
    }

    @Test
    void describeCauseNamesTheReason() {
        assertEquals("connection refused", LittleVoice.describeCause(new java.net.ConnectException()));
        assertEquals("connection refused",
                LittleVoice.describeCause(new IOException(null, new java.net.ConnectException())));
        assertEquals("Connection refused (127.0.0.1:9)",
                LittleVoice.describeCause(new java.net.ConnectException("Connection refused (127.0.0.1:9)")));
        assertEquals("unknown host api.example.invalid",
                LittleVoice.describeCause(new java.net.UnknownHostException("api.example.invalid")));
        assertEquals("unknown host",
                LittleVoice.describeCause(new IOException(new java.net.UnknownHostException())));
        // what Java's HttpClient throws for a host that doesn't resolve
        java.net.ConnectException outer = new java.net.ConnectException();
        java.net.ConnectException inner = new java.net.ConnectException();
        inner.initCause(new java.nio.channels.UnresolvedAddressException());
        outer.initCause(inner);
        assertEquals("unknown host", LittleVoice.describeCause(outer));
        // ...and for a refused connection
        java.net.ConnectException refused = new java.net.ConnectException();
        refused.initCause(new java.nio.channels.ClosedChannelException());
        assertEquals("connection refused", LittleVoice.describeCause(refused));
        assertEquals("TLS error: bad certificate",
                LittleVoice.describeCause(new javax.net.ssl.SSLHandshakeException("bad certificate")));
        assertEquals("stream reset", LittleVoice.describeCause(new IOException("stream reset")));
        assertEquals("EOFException", LittleVoice.describeCause(new java.io.EOFException()));
    }

    @Test
    void timeoutRaisesApiTimeoutException() {
        server.replyAfter(2000, 200, Fixtures.HEALTH_OK);
        LittleVoice lv = client().timeout(Duration.ofMillis(200)).maxRetries(0).build();
        ApiTimeoutException e = assertThrows(ApiTimeoutException.class, lv::health);
        assertInstanceOf(ApiConnectionException.class, e);
        assertInstanceOf(LittleVoiceException.class, e);
    }

    @Test
    void retryDelayRules() {
        assertEquals(Duration.ofSeconds(60), LittleVoice.retryDelay(0, 600.0));
        assertEquals(Duration.ofMillis(1500), LittleVoice.retryDelay(0, 1.5));
        for (int i = 0; i < 50; i++) {
            assertBetween(LittleVoice.retryDelay(10, null), 6, 10);
        }
        assertNull(LittleVoice.parseRetryAfter("Wed, 21 Oct 2026 07:28:00 GMT"));
    }

    private static void assertBetween(Duration d, double lo, double hi) {
        double s = d.toNanos() / 1e9;
        assertTrue(s >= lo && s <= hi, s + " not in [" + lo + ", " + hi + "]");
    }

    // ---- response models -----------------------------------------------------------------------

    @Test
    void scoreGopParsesAndIgnoresUnknownFields() {
        server.reply(200, Fixtures.SCORE_GOP);
        ScoreResult r = client().build().score(shipRequest());
        assertEquals("gop", r.mode());
        assertEquals(50.0, r.gopThreshold());
        assertEquals(72, r.meanScore());
        assertEquals("0.4.0", r.littlevoiceVersion());
        assertEquals(3, r.counts().expectedPhones());
        ScoredWord w = r.words().get(0);
        assertTrue(w.correct());
        assertEquals(Boolean.FALSE, w.matchCorrect());
        assertEquals(72, w.score());
        assertEquals("s", w.soundedLike().get("ʃ"));
        assertEquals(31, w.phoneScores().get(0).score());
        assertEquals("substitution", w.errors().get(0).type());
        assertEquals(0.12, r.alignment().get(0).start());
        assertEquals(1, r.notes().size());
        assertEquals("ship", r.raw().path("words").get(0).path("word").asText());
        assertTrue(r.raw().has("brand_new_top_field"));
        assertEquals("payg", r.usage().tier());
    }

    @Test
    void absentListsAreEmpty() {
        server.reply(200, Fixtures.SCORE_MINIMAL);
        ScoreResult r = client().build().score(shipRequest());
        assertNull(r.gopThreshold());
        assertNull(r.meanScore());
        assertTrue(r.alignment().isEmpty());
        assertTrue(r.notes().isEmpty());
        ScoredWord w = r.words().get(0);
        assertNull(w.start());
        assertNull(w.score());
        assertNull(w.matchCorrect());
        assertTrue(w.errors().isEmpty());
        assertTrue(w.phoneScores().isEmpty());
        assertTrue(w.soundedLike().isEmpty());
        assertNull(r.usage());
    }

    @Test
    void readParses() {
        server.reply(200, Fixtures.READ);
        ReadResult r = client().build().read(ReadRequest.builder().audio(AUDIO).passage("Sam has a dog").build());
        assertEquals(42.5, r.wordsCorrectPerMinute());
        assertEquals(0.75, r.accuracy());
        assertEquals("Sam has a dog.", r.passage());
        assertEquals(4, r.passageWords());
        assertEquals("possible_misread", r.words().get(1).result());
        assertEquals("correct", r.words().get(1).wordModel());
        assertEquals("the", r.words().get(2).said());
        assertEquals("ð ə", r.words().get(2).saidIpa());
        assertEquals("ə", r.words().get(2).expectedIpa());
        assertNull(r.words().get(0).saidIpa());
        assertEquals("some_future_result", r.words().get(3).result());
        assertEquals(-1, r.insertions().get(0).afterIndex());
        assertEquals(List.of("noisy_audio"), r.flags());
        assertNull(r.audioQuality().snrDb());
        assertTrue(r.audioQuality().noisy());
        assertNull(r.gpuSeconds());
        assertEquals(40.0, r.misreadThreshold());
    }

    @Test
    void explainParses() {
        server.reply(200, Fixtures.EXPLAIN);
        ExplainResult r = client().build().explain(ExplainRequest.builder().audio(AUDIO)
                .prompt("How did you solve 23 + 18?").keyTerms(List.of("tens", "regroup", "because")).build());
        assertEquals("0.5.0", r.littlevoiceVersion());
        assertEquals("um I put the the tens together no I mean I regrouped", r.transcript());
        assertEquals("How did you solve 23 + 18?", r.prompt());

        assertEquals(12, r.words().size());
        ExplainWord um = r.words().get(0);
        assertEquals("um", um.word());
        assertEquals(0.2, um.start());
        assertEquals(0.4, um.end());
        assertEquals(0.91, um.confidence());
        assertTrue(um.filler());
        assertFalse(um.fillerBefore());
        assertFalse(um.timingEstimated());
        assertTrue(r.words().get(5).fillerBefore());
        assertFalse(r.words().get(5).filler());
        ExplainWord last = r.words().get(11);
        assertNull(last.start());
        assertNull(last.end());
        assertNull(last.confidence());
        assertTrue(last.timingEstimated());

        ExplainTiming t = r.timing();
        assertEquals(4.5, t.durationS());
        assertEquals(2.0, t.speechS());
        assertEquals(300.0, t.wordsPerMinute());
        assertEquals(700, t.pauseThresholdMs());
        assertEquals(1.2, t.longestPauseS());
        assertEquals(new Pause(1.4, 2.6, 1.2, 5, 6), t.pauses().get(0));
        assertNull(t.pauses().get(1).afterWord());
        assertEquals(0, t.pauses().get(1).beforeWord());

        assertEquals(2, r.fillers().count());
        assertEquals(List.of("um"), r.fillers().words());
        assertTrue(r.fillers().approximate());
        assertEquals(new InferredFiller(5, 0.98), r.fillers().inferred().get(0));
        assertNull(r.fillers().inferred().get(1).at());

        SelfCorrection repeat = r.selfCorrections().get(0);
        assertEquals(SelfCorrectionTypes.REPEAT, repeat.type());
        assertEquals("the the", repeat.said());
        assertEquals(List.of(3, 4), repeat.words());
        assertEquals(0.8, repeat.start());
        SelfCorrection restart = r.selfCorrections().get(1);
        assertEquals(SelfCorrectionTypes.RESTART, restart.type());
        assertNull(restart.start());
        assertNull(restart.end());
        assertEquals(List.of(7, 11), restart.words());
        assertEquals("some_future_type", r.selfCorrections().get(2).type());

        assertEquals(3, r.keyTerms().size());
        assertEquals(new KeyTerm("tens", true, 1, List.of(1.0)), r.keyTerms().get(0));
        KeyTerm regroup = r.keyTerms().get(1);
        assertEquals(1, regroup.times().size());
        assertNull(regroup.times().get(0));
        KeyTerm because = r.keyTerms().get(2);
        assertFalse(because.said());
        assertEquals(0, because.count());
        assertTrue(because.times().isEmpty());

        assertEquals(new LowConfidenceWord(5, "tens", 1.0, 0.41), r.lowConfidenceWords().get(0));
        assertEquals(List.of(ExplainFlags.NOISY_AUDIO, ExplainFlags.CONFIDENCE_UNAVAILABLE), r.flags());
        assertEquals(1, r.notes().size());
        assertEquals(1, r.chunks().size());
        assertFalse(r.chunks().get(0).forcedCut());
        assertNull(r.audioQuality().snrDb());
        assertTrue(r.audioQuality().noisy());
        assertEquals(4.5, r.durationS());
        assertEquals(0.4, r.phoneticS());
        assertEquals("gpu", r.phoneticOn());
        assertEquals(1.2, r.wordServiceS());
        assertEquals(1.6, r.gpuSeconds());
        assertEquals(1.9, r.processingS());
        assertEquals("payg", r.usage().tier());
        assertEquals(98.5, r.usage().minutesRemaining());
        assertEquals(1, r.raw().path("words").get(11).path("new_word_field").asInt());
        assertThrows(UnsupportedOperationException.class, () -> r.keyTerms().add(because));
    }

    @Test
    void explainParsesNullAndAbsentFields() {
        server.reply(200, Fixtures.EXPLAIN_EMPTY);
        ExplainResult r = client().build().explain(new ByteArrayInputStream(AUDIO));
        assertEquals("", r.transcript());
        assertTrue(r.words().isEmpty());
        assertNull(r.timing().speechS());
        assertNull(r.timing().wordsPerMinute());
        assertEquals(900, r.timing().pauseThresholdMs());
        assertTrue(r.timing().pauses().isEmpty());
        assertEquals(0.0, r.timing().longestPauseS());
        assertEquals(0, r.fillers().count());
        assertFalse(r.fillers().approximate());
        assertTrue(r.selfCorrections().isEmpty());
        assertTrue(r.keyTerms().isEmpty());
        assertTrue(r.lowConfidenceWords().isEmpty());
        assertEquals(List.of(ExplainFlags.NO_WORDS_RECOGNISED), r.flags());
        assertTrue(r.notes().isEmpty()); // absent in the body
        assertTrue(r.chunks().isEmpty());
        assertEquals(12.5, r.audioQuality().snrDb());
        assertNull(r.gpuSeconds());
        assertNull(r.prompt());
        assertNull(r.usage());
    }

    @Test
    void explainErrorsMapLikeRead() {
        server.reply(422, Fixtures.error("bad_request", "key term too long: 'x' (at most 6 words)", null));
        LittleVoice lv = client().build();
        ApiException e = assertThrows(ApiException.class,
                () -> lv.explain(ExplainRequest.builder().audio(AUDIO).keyTerms("x").build()));
        assertEquals(ApiException.class, e.getClass());
        assertEquals(422, e.getStatus());
        assertEquals(ErrorCodes.BAD_REQUEST, e.getCode());
        assertEquals(1, server.count());

        server.reply(429, Fixtures.error("daily_passage_limit", "Used today.", null), Map.of("Retry-After", "3600"));
        RateLimitException limit = assertThrows(RateLimitException.class, () -> lv.explain(AUDIO));
        assertEquals(ErrorCodes.DAILY_PASSAGE_LIMIT, limit.getCode());
        assertEquals(2, server.count()); // not retried
        assertTrue(sleeps.isEmpty());

        server.reply(503, Fixtures.error("word_service_unavailable", "Down.", null))
                .reply(200, Fixtures.EXPLAIN);
        assertEquals(3, lv.explain(AUDIO).keyTerms().size()); // 503 is retried
        assertEquals(4, server.count());
        assertEquals(1, sleeps.size());
    }

    @Test
    void usageMinutesRemainingIsANumberOnEveryTier() {
        server.reply(200, Fixtures.SCORE_GOP).reply(200, Fixtures.READ);
        LittleVoice lv = client().build();
        Usage paid = lv.score(shipRequest()).usage();
        assertEquals(98.5, paid.minutesRemaining());
        assertEquals(59, paid.requestsRemainingThisMinute());
        assertEquals("2027-06-01", paid.nextExpiry());
        assertEquals(0.045, paid.rateUsdPerMinute());
        assertEquals(2, paid.thisCallSeconds());
        assertEquals("calendar_month", paid.minutesUsedPeriod());

        Usage custom = lv.read(ReadRequest.builder().audio(AUDIO).passage("Sam").build()).usage();
        assertEquals(412.5, custom.minutesRemaining());
        assertNull(custom.requestsRemainingThisMinute());
        assertEquals(0.04333, custom.rateUsdPerMinute());
        assertEquals("2027-03-01", custom.nextExpiry());
        assertEquals("calendar_month", custom.minutesUsedPeriod());
    }

    @Test
    void healthReturnsOn200And503() {
        server.reply(200, Fixtures.HEALTH_OK).reply(503, Fixtures.HEALTH_LOADING);
        LittleVoice lv = client().build();
        Health ok = lv.health();
        assertTrue(ok.isOk());
        assertEquals(4, ok.threads());
        assertEquals("configured", ok.wordService());
        assertEquals("0.4.0", ok.littlevoiceVersion());
        assertEquals("/healthz", server.last().path());

        Health loading = lv.health();
        assertEquals("loading", loading.status());
        assertFalse(loading.isOk());
        assertNull(loading.detail());
        assertNull(loading.threads());
        assertEquals("down", loading.wordService());
        assertEquals(2, server.count()); // a 503 health body is returned, not retried
        assertTrue(sleeps.isEmpty());
    }

    @Test
    void warmupPostsWithSourceSdk() {
        server.reply(202, "{\"status\":\"warming\"}");
        WarmupResult r = client().build().warmup();
        assertEquals(WarmupStatuses.WARMING, r.status());
        assertEquals("warming", r.raw().path("status").asText());
        FakeServer.Recorded req = server.last();
        assertEquals("POST", req.method());
        assertEquals("/v1/warmup", req.path());
        assertEquals("source=sdk", req.rawQuery());
        assertEquals(0, req.body().length);
    }

    @Test
    void warmupRateLimitedThrowsRateLimitException() {
        for (int i = 0; i < 3; i++) {
            server.reply(429, Fixtures.error("rate_limited", "Too many warm-ups from this address.", null),
                    Map.of("Retry-After", "30"));
        }
        RateLimitException e = assertThrows(RateLimitException.class, () -> client().build().warmup());
        assertEquals(429, e.getStatus());
        assertEquals("rate_limited", e.getCode());
        assertEquals(30.0, e.getRetryAfter());
        assertEquals(1, server.count()); // not retried: a warm-up 429 can ask to wait an hour
    }

    @Test
    void warmupStillRetries503() {
        server.reply(503, Fixtures.error("unavailable", "Busy.", null))
                .reply(202, "{\"status\":\"warm\"}");
        assertEquals(WarmupStatuses.WARM, client().build().warmup().status());
        assertEquals(2, server.count());
    }

    @Test
    void warmupTurnedOffIs404() {
        server.reply(404, "{\"detail\":\"Not Found\"}");
        ApiException e = assertThrows(ApiException.class, () -> client().build().warmup());
        assertEquals(404, e.getStatus());
        assertEquals(1, server.count());
    }

    // ---- buying minutes ------------------------------------------------------------------------

    @Test
    void pricingGetsAndParsesEveryField() {
        server.reply(200, Fixtures.PRICING);
        PricingResult p = client().build().pricing();
        FakeServer.Recorded req = server.last();
        assertEquals("GET", req.method());
        assertEquals("/v1/pricing", req.path());
        assertNull(req.rawQuery());
        assertEquals("Bearer lv_test_123", req.header("Authorization"));
        assertEquals("application/json", req.header("Accept"));
        assertEquals("littlevoice-java/0.1.0", req.header("User-Agent"));
        assertEquals(0, req.body().length);

        assertEquals("usd", p.currency());
        assertEquals(2, p.priceBookVersion());
        assertEquals(30, p.freeMinutes());
        assertFalse(p.freeMinutesNeedCard());
        assertEquals(new PricingBilling("second", 1, 1), p.billing());
        assertEquals(new PricingExpiry(12, true), p.expiry());
        assertEquals(2, p.packs().size());
        assertEquals(new PricePack("starter", "Starter", 200, 1000, "10.00", "5", "0.05"), p.packs().get(0));
        assertEquals(new PricePack("school", "School", 5000, 20000, "200.00", "4", "0.04"), p.packs().get(1));
        assertEquals(new java.math.BigDecimal("10.00"), new java.math.BigDecimal(p.packs().get(0).priceUsd()));
        assertEquals("usd", p.raw().path("currency").asText());
    }

    @Test
    void pricingNeedsNoKey() {
        server.reply(200, Fixtures.PRICING);
        LittleVoice.builder().apiKey(null).baseUrl(server.url()).build().pricing();
        assertNull(server.last().header("Authorization"));
        assertEquals("littlevoice-java/0.1.0", server.last().header("User-Agent"));
    }

    @Test
    void pricingWithNoPacksIsAnEmptyList() {
        server.reply(200, "{\"currency\":\"usd\",\"price_book_version\":1,\"free_minutes\":30}");
        PricingResult p = client().build().pricing();
        assertTrue(p.packs().isEmpty());
        assertNull(p.billing());
        assertNull(p.expiry());
    }

    @Test
    void pricingUnavailableIsRetriedThenThrown() {
        for (int i = 0; i < 3; i++) {
            server.reply(503, Fixtures.error("pricing_unavailable", "Prices can't be loaded right now.", null));
        }
        ApiException e = assertThrows(ApiException.class, () -> client().build().pricing());
        assertEquals(ErrorCodes.PRICING_UNAVAILABLE, e.getCode());
        assertEquals(503, e.getStatus());
        assertEquals(3, server.count());
    }

    @Test
    void offersGetsAndParsesEveryField() {
        server.reply(200, Fixtures.OFFERS);
        OffersResult r = client().build().offers();
        FakeServer.Recorded req = server.last();
        assertEquals("GET", req.method());
        assertEquals("/v1/offers", req.path());
        assertEquals("Bearer lv_test_123", req.header("Authorization"));
        assertEquals("application/json", req.header("Accept"));
        assertEquals(0, req.body().length);

        assertEquals(2, r.offers().size());
        assertEquals(new Offer("6f1c2a9e-1b2c-4d3e-8f90-123456789abc", "District 50k", 50000, "0.035", "1750.00",
                "2027-01-31"), r.offers().get(0));
        Offer pilot = r.offers().get(1);
        assertEquals("Pilot", pilot.name());
        assertNull(pilot.lastBuyOn());
        assertEquals(98.5, r.usage().minutesRemaining());
        assertEquals(2, r.raw().path("offers").size());
    }

    @Test
    void noOffersIsAnEmptyList() {
        server.reply(200, "{\"offers\":[]}");
        OffersResult r = client().build().offers();
        assertTrue(r.offers().isEmpty());
        assertNull(r.usage());
    }

    @Test
    void offersWithoutAKeyIsAnAuthenticationError() {
        server.reply(401, Fixtures.error("invalid_api_key", "Custom offers need an API key.", null));
        AuthenticationException e = assertThrows(AuthenticationException.class,
                () -> LittleVoice.builder().apiKey(null).baseUrl(server.url()).build().offers());
        assertEquals(ErrorCodes.INVALID_API_KEY, e.getCode());
        assertEquals(1, server.count());
        assertTrue(e.getMessage().startsWith("Custom offers need an API key."));
        assertTrue(e.getMessage().contains("LITTLEVOICE_API_KEY"));
        assertTrue(e.getMessage().contains("https://littlevoicelabs.com/signup"));
    }

    @Test
    void purchasesGetsAndParsesEveryField() {
        server.reply(200, Fixtures.PURCHASES);
        PurchasesResult r = client().build().purchases();
        FakeServer.Recorded req = server.last();
        assertEquals("GET", req.method());
        assertEquals("/v1/purchases", req.path());
        assertEquals("Bearer lv_test_123", req.header("Authorization"));
        assertEquals(0, req.body().length);

        assertEquals(2, r.purchases().size());
        assertEquals(new Purchase("9d8c7b6a-0000-4000-8000-00000000000a", null, "6f1c2a9e-1b2c-4d3e-8f90-123456789abc",
                "District 50k", 50000, "1750.00", "payment_pending", "2026-12-20T10:15:00+00:00", null),
                r.purchases().get(0));
        assertEquals(new Purchase("9d8c7b6a-0000-4000-8000-00000000000b", "starter", null, "Starter", 200, "10.00",
                "paid", "2026-12-01T09:00:00+00:00", "2026-12-01T09:02:30+00:00"), r.purchases().get(1));
        assertEquals("payg", r.usage().tier());
        assertEquals(2, r.raw().path("purchases").size());
    }

    @Test
    void noPurchasesIsAnEmptyList() {
        server.reply(200, "{}");
        assertTrue(client().build().purchases().purchases().isEmpty());
    }

    @Test
    void purchasesStillRetries503() {
        server.reply(503, Fixtures.error("service_unavailable", "Busy.", null))
                .reply(200, Fixtures.PURCHASES);
        assertEquals(2, client().build().purchases().purchases().size());
        assertEquals(2, server.count());
        assertEquals(1, sleeps.size());
    }

    @Test
    void checkoutPostsAPackAsJson() {
        server.reply(201, Fixtures.CHECKOUT);
        CheckoutResult c = client().build().checkout(CheckoutRequest.pack("starter"));
        FakeServer.Recorded req = server.last();
        assertEquals("POST", req.method());
        assertEquals("/v1/checkout", req.path());
        assertNull(req.rawQuery());
        assertEquals("Bearer lv_test_123", req.header("Authorization"));
        assertEquals("application/json", req.header("Accept"));
        assertEquals("application/json", req.header("Content-Type"));
        assertEquals("littlevoice-java/0.1.0", req.header("User-Agent"));
        assertEquals("{\"pack\":\"starter\"}", req.bodyText());

        assertEquals("9d8c7b6a-0000-4000-8000-00000000000c", c.checkoutId());
        assertEquals("https://checkout.stripe.com/c/pay/cs_test_abc", c.checkoutUrl());
        assertEquals(new CheckoutPurchase("starter", null, "Starter", 200, "10.00", 2), c.purchase());
        assertEquals(98.5, c.usage().minutesRemaining());
        assertEquals("starter", c.raw().path("purchase").path("pack_code").asText());
    }

    @Test
    void checkoutPostsAnOfferAsJson() {
        server.reply(201, "{\"checkout_id\":\"c1\",\"checkout_url\":\"https://checkout.stripe.com/c/pay/cs_test_x\","
                + "\"purchase\":{\"pack_code\":null,\"offer_id\":\"6f1c2a9e-1b2c-4d3e-8f90-123456789abc\","
                + "\"name\":\"District 50k\",\"minutes\":50000,\"price_usd\":\"1750.00\",\"price_book_version\":2}}");
        CheckoutResult c = client().build().checkout(CheckoutRequest.offer("6f1c2a9e-1b2c-4d3e-8f90-123456789abc"));
        assertEquals("{\"offer\":\"6f1c2a9e-1b2c-4d3e-8f90-123456789abc\"}", server.last().bodyText());
        assertEquals("application/json", server.last().header("Content-Type"));
        assertNull(c.purchase().packCode());
        assertEquals("6f1c2a9e-1b2c-4d3e-8f90-123456789abc", c.purchase().offerId());
        assertEquals(50000, c.purchase().minutes());
        assertEquals("1750.00", c.purchase().priceUsd());
        assertNull(c.usage()); // usage is optional on a checkout
    }

    @Test
    void checkoutJsonEscapesTheValue() {
        server.reply(201, Fixtures.CHECKOUT);
        client().build().checkout(CheckoutRequest.pack("a\"b"));
        assertEquals("{\"pack\":\"a\\\"b\"}", server.last().bodyText());
    }

    @Test
    void checkoutValidation() {
        assertThrows(IllegalArgumentException.class, () -> CheckoutRequest.pack(null));
        assertThrows(IllegalArgumentException.class, () -> CheckoutRequest.pack(""));
        assertThrows(IllegalArgumentException.class, () -> CheckoutRequest.pack("  "));
        assertThrows(IllegalArgumentException.class, () -> CheckoutRequest.offer(null));
        assertThrows(IllegalArgumentException.class, () -> CheckoutRequest.offer(""));
        assertThrows(IllegalArgumentException.class, () -> CheckoutRequest.offer("\t"));
        assertThrows(NullPointerException.class, () -> client().build().checkout(null));
        assertEquals(0, server.count());
    }

    @Test
    void checkoutIsNotRetriedOn503() {
        for (int i = 0; i < 3; i++) {
            server.reply(503, Fixtures.error("billing_unavailable", "Buying minutes isn't open yet.", null));
        }
        ApiException e = assertThrows(ApiException.class,
                () -> client().build().checkout(CheckoutRequest.pack("starter")));
        assertEquals(503, e.getStatus());
        assertEquals(ErrorCodes.BILLING_UNAVAILABLE, e.getCode());
        assertEquals("Buying minutes isn't open yet.", e.getMessage());
        assertEquals(1, server.count());
        assertTrue(sleeps.isEmpty());
    }

    @Test
    void checkoutIsNotRetriedOnARetryable429() {
        server.reply(429, Fixtures.error("rate_limited", "Slow down.", null), Map.of("Retry-After", "1"))
                .reply(201, Fixtures.CHECKOUT);
        assertThrows(RateLimitException.class, () -> client().build().checkout(CheckoutRequest.pack("starter")));
        assertEquals(1, server.count());
        assertTrue(sleeps.isEmpty());
    }

    @Test
    void checkoutIsNotRetriedOnATimeout() {
        server.replyAfter(2000, 201, Fixtures.CHECKOUT).reply(201, Fixtures.CHECKOUT);
        LittleVoice lv = client().timeout(Duration.ofMillis(200)).build();
        assertThrows(ApiTimeoutException.class, () -> lv.checkout(CheckoutRequest.pack("starter")));
        assertEquals(1, server.count());
        assertTrue(sleeps.isEmpty());
    }

    @Test
    void checkoutIsNotRetriedOnAConnectionError() throws IOException {
        int port;
        try (ServerSocket s = new ServerSocket(0)) {
            port = s.getLocalPort();
        }
        LittleVoice lv = LittleVoice.builder().apiKey("k").baseUrl("http://127.0.0.1:" + port).sleeper(sleeps::add).build();
        ApiConnectionException e = assertThrows(ApiConnectionException.class,
                () -> lv.checkout(CheckoutRequest.pack("starter")));
        assertEquals("Connection error: POST http://127.0.0.1:" + port + "/v1/checkout: connection refused", e.getMessage());
        assertTrue(sleeps.isEmpty()); // one attempt, no retry
    }

    @Test
    void checkoutErrorsMapToApiException() {
        server.reply(404, Fixtures.error("unknown_pack", "There is no pack called 'gold' on sale.", null))
                .reply(404, Fixtures.error("unknown_offer", "There is no open offer with that id on this account.", null))
                .reply(422, Fixtures.error("invalid_request", "Send either a pack code or an offer id.", null));
        LittleVoice lv = client().build();
        ApiException pack = assertThrows(ApiException.class, () -> lv.checkout(CheckoutRequest.pack("gold")));
        assertEquals(ErrorCodes.UNKNOWN_PACK, pack.getCode());
        assertEquals(404, pack.getStatus());
        ApiException offer = assertThrows(ApiException.class, () -> lv.checkout(CheckoutRequest.offer("nope")));
        assertEquals(ErrorCodes.UNKNOWN_OFFER, offer.getCode());
        ApiException invalid = assertThrows(ApiException.class, () -> lv.checkout(CheckoutRequest.pack("x")));
        assertEquals(ErrorCodes.INVALID_REQUEST, invalid.getCode());
        assertEquals(422, invalid.getStatus());
        assertEquals(ApiException.class, invalid.getClass());
        assertEquals(3, server.count());
    }

    @Test
    void numberFormatting() {
        assertEquals("50", Multipart.format(50.0));
        assertEquals("0.5", Multipart.format(0.5));
        assertEquals("0.0001", Multipart.format(1e-4));
        assertEquals("100", Multipart.format(1e2));
        assertEquals("3", Multipart.format(3));
    }
}
