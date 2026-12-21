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
        assertNull(t.models().phonetic());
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
        assertEquals("abc123", r.model().revision());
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
        assertEquals("p", r.models().phonetic().id());
        assertEquals(40.0, r.misreadThreshold());
    }

    @Test
    void usageMinutesRemainingNumberAndUnlimited() {
        server.reply(200, Fixtures.SCORE_GOP).reply(200, Fixtures.READ);
        LittleVoice lv = client().build();
        Usage paid = lv.score(shipRequest()).usage();
        assertEquals(98.5, paid.minutesRemaining());
        assertFalse(paid.minutesUnlimited());
        assertEquals(59, paid.requestsRemainingThisMinute());
        assertEquals("2027-06-01", paid.nextExpiry());
        assertEquals(0.045, paid.rateUsdPerMinute());
        assertEquals(2, paid.thisCallSeconds());
        assertNull(paid.cycleEnds());

        Usage custom = lv.read(ReadRequest.builder().audio(AUDIO).passage("Sam").build()).usage();
        assertNull(custom.minutesRemaining());
        assertTrue(custom.minutesUnlimited());
        assertNull(custom.requestsRemainingThisMinute());
        assertEquals(3.61, custom.cycleCostUsd());
        assertEquals("2027-01-01T00:00:00Z", custom.cycleEnds());
        assertEquals("cycle", custom.minutesUsedPeriod());
    }

    @Test
    void healthReturnsOn200And503() {
        server.reply(200, Fixtures.HEALTH_OK).reply(503, Fixtures.HEALTH_LOADING);
        LittleVoice lv = client().build();
        Health ok = lv.health();
        assertTrue(ok.isOk());
        assertEquals(4, ok.threads());
        assertEquals("configured", ok.wordService());
        assertEquals("w", ok.wordModel().id());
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
    void numberFormatting() {
        assertEquals("50", Multipart.format(50.0));
        assertEquals("0.5", Multipart.format(0.5));
        assertEquals("0.0001", Multipart.format(1e-4));
        assertEquals("100", Multipart.format(1e2));
        assertEquals("3", Multipart.format(3));
    }
}
