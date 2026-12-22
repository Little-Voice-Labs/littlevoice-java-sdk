package com.littlevoicelabs;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** One-line calls, audio from paths and URLs, the plain score option names, and the samples. */
class SimpleApiTest {
    private static final byte[] AUDIO = "RIFF....WAVEfake".getBytes(StandardCharsets.ISO_8859_1);

    private FakeServer server;
    /** Requests the URL host received: method, path and headers. */
    private final List<FakeServer.Recorded> downloads = new CopyOnWriteArrayList<>();

    @BeforeEach
    void start() throws IOException {
        server = new FakeServer();
        server.route("/files/", exchange -> {
            record(exchange);
            send(exchange, 200, AUDIO, AUDIO.length);
        });
        server.route("/missing/", exchange -> {
            record(exchange);
            send(exchange, 404, "not here".getBytes(StandardCharsets.UTF_8), 8);
        });
        server.route("/moved/", exchange -> {
            record(exchange);
            exchange.getResponseHeaders().set("Location", "/files/moved-target.wav");
            send(exchange, 302, new byte[0], -1);
        });
        server.route("/huge-declared/", exchange -> {
            record(exchange);
            // Declares 60 MB; the client must refuse before reading it.
            exchange.sendResponseHeaders(200, 60L * 1024 * 1024);
            exchange.close();
        });
        server.route("/huge-chunked/", exchange -> {
            record(exchange);
            exchange.sendResponseHeaders(200, 0); // chunked, no Content-Length
            byte[] block = new byte[1024 * 1024];
            try (OutputStream out = exchange.getResponseBody()) {
                for (int i = 0; i < 51; i++) {
                    out.write(block);
                }
            } catch (IOException ignored) {
                // the client stopped reading
            } finally {
                exchange.close();
            }
        });
    }

    @AfterEach
    void stop() {
        server.close();
    }

    private void record(HttpExchange exchange) throws IOException {
        byte[] body = exchange.getRequestBody().readAllBytes();
        downloads.add(new FakeServer.Recorded(exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
                exchange.getRequestURI().getRawQuery(), Map.copyOf(exchange.getRequestHeaders()), body));
    }

    private static void send(HttpExchange exchange, int status, byte[] body, long length) throws IOException {
        exchange.sendResponseHeaders(status, length);
        if (body.length > 0) {
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        }
        exchange.close();
    }

    private LittleVoice client() {
        return LittleVoice.builder().apiKey("lv_test_123").baseUrl(server.url()).sleeper(d -> { }).build();
    }

    private static String audioPart(FakeServer.Recorded r) {
        return r.bodyText();
    }

    // ---- one-line calls ------------------------------------------------------------------------

    @Test
    void positionalScoreAndReadTakeAPathString(@TempDir Path dir) throws IOException {
        Path wav = dir.resolve("ship.wav");
        Files.write(wav, AUDIO);
        server.reply(200, Fixtures.SCORE_MINIMAL).reply(200, Fixtures.SCORE_MINIMAL).reply(200, Fixtures.SCORE_MINIMAL);
        LittleVoice lv = client();

        lv.score(wav.toString(), "ship");
        FakeServer.Recorded r = server.last();
        assertEquals("/v1/score", r.path());
        assertEquals("ship", r.field("text"));
        assertNull(r.field("mode"));
        assertTrue(r.bodyText().contains("filename=\"ship.wav\"\r\nContent-Type: application/octet-stream\r\n\r\nRIFF....WAVEfake\r\n"));

        lv.score(wav, "ship red");
        assertEquals("ship red", server.last().field("text"));
        assertTrue(server.last().bodyText().contains("filename=\"ship.wav\""));

        lv.score(AUDIO, "ship");
        assertTrue(server.last().bodyText().contains("filename=\"audio\""));

        server.reply(200, Fixtures.READ).reply(200, Fixtures.READ).reply(200, Fixtures.READ);
        lv.read(wav.toString(), "Sam has a dog.");
        assertEquals("/v1/read", server.last().path());
        assertEquals("Sam has a dog.", server.last().field("passage"));
        lv.read(wav, "Sam has a dog.");
        assertTrue(server.last().bodyText().contains("filename=\"ship.wav\""));
        lv.read(AUDIO, "Sam has a dog.");
        assertTrue(server.last().bodyText().contains("filename=\"audio\""));
    }

    @Test
    void positionalExplainPhonemesTranscribeTakeAPathString(@TempDir Path dir) throws IOException {
        Path wav = dir.resolve("clip.wav");
        Files.write(wav, AUDIO);
        server.reply(200, Fixtures.EXPLAIN).reply(200, Fixtures.PHONEMES).reply(200, Fixtures.TRANSCRIBE);
        LittleVoice lv = client();
        lv.explain(wav.toString());
        assertEquals("/v1/explain", server.last().path());
        assertTrue(server.last().bodyText().contains("filename=\"clip.wav\""));
        lv.phonemes(wav.toString());
        assertEquals("/v1/phonemes", server.last().path());
        lv.transcribe(wav.toString());
        assertEquals("/v1/transcribe", server.last().path());
        assertTrue(server.last().bodyText().contains("RIFF....WAVEfake"));
    }

    @Test
    void positionalArgumentsAreValidatedBeforeAnyRequest() {
        LittleVoice lv = client();
        assertThrows(IllegalArgumentException.class, () -> lv.score(AUDIO, " "));
        assertThrows(IllegalArgumentException.class, () -> lv.read(AUDIO, ""));
        assertThrows(IllegalArgumentException.class, () -> lv.score("", "ship"));
        assertThrows(NullPointerException.class, () -> lv.score((String) null, "ship"));
        assertThrows(java.io.UncheckedIOException.class, () -> lv.score("/no/such/file.wav", "ship"));
        assertEquals(0, server.count());
    }

    // ---- audio from a URL ----------------------------------------------------------------------

    @Test
    void urlIsDownloadedWithoutTheApiKeyAndUploaded() {
        server.reply(200, Fixtures.SCORE_MINIMAL);
        client().score(server.url() + "/files/sub/ship.wav?sig=secret#frag", "ship");

        assertEquals(1, downloads.size());
        FakeServer.Recorded d = downloads.get(0);
        assertEquals("GET", d.method());
        assertEquals("/files/sub/ship.wav", d.path());
        assertEquals("sig=secret", d.rawQuery());
        assertNull(d.header("Authorization"));
        String agent = d.header("User-Agent");
        assertTrue(agent == null || !agent.contains("littlevoice"), agent);
        for (String name : d.headers().keySet()) {
            assertFalse(name.toLowerCase(java.util.Locale.ROOT).contains("littlevoice"), name);
        }

        FakeServer.Recorded r = server.last();
        assertEquals("/v1/score", r.path());
        assertEquals("Bearer lv_test_123", r.header("Authorization"));
        assertTrue(r.bodyText().contains("filename=\"ship.wav\"\r\nContent-Type: application/octet-stream\r\n\r\nRIFF....WAVEfake\r\n"));
    }

    @Test
    void urlSchemeIsCaseInsensitiveAndEveryMethodTakesOne() {
        server.reply(200, Fixtures.READ).reply(200, Fixtures.EXPLAIN).reply(200, Fixtures.PHONEMES)
                .reply(200, Fixtures.TRANSCRIBE);
        LittleVoice lv = client();
        String url = server.url().replace("http://", "HTTP://") + "/files/reading.webm";
        lv.read(url, "Sam has a dog.");
        assertTrue(server.last().bodyText().contains("filename=\"reading.webm\""));
        lv.explain(url);
        lv.phonemes(url);
        lv.transcribe(url);
        assertEquals(4, downloads.size());
        assertEquals("/v1/transcribe", server.last().path());
    }

    @Test
    void builderTakesUriAndExplicitFilenameWins() {
        server.reply(200, Fixtures.EXPLAIN).reply(200, Fixtures.EXPLAIN);
        LittleVoice lv = client();
        lv.explain(ExplainRequest.builder().audio(URI.create(server.url() + "/files/a.ogg"))
                .filename("renamed.ogg").prompt("Why?").build());
        assertTrue(server.last().bodyText().contains("filename=\"renamed.ogg\""));
        assertEquals("Why?", server.last().field("prompt"));

        // No last path segment: the upload is called "audio".
        lv.explain(ExplainRequest.builder().audio(server.url() + "/files/").build());
        assertTrue(server.last().bodyText().contains("filename=\"audio\""));
    }

    @Test
    void redirectsAreFollowedAndTheNameComesFromTheGivenUrl() {
        server.reply(200, Fixtures.PHONEMES);
        client().phonemes(server.url() + "/moved/start.wav");
        assertEquals(List.of("/moved/start.wav", "/files/moved-target.wav"),
                downloads.stream().map(FakeServer.Recorded::path).toList());
        downloads.forEach(d -> assertNull(d.header("Authorization")));
        assertTrue(server.last().bodyText().contains("filename=\"start.wav\""));
    }

    @Test
    void downloadErrorIsALittleVoiceExceptionNotAnApiException() {
        LittleVoiceException e = assertThrows(LittleVoiceException.class,
                () -> client().score(server.url() + "/missing/clip.wav?token=secret", "ship"));
        assertFalse(e instanceof ApiException);
        assertEquals("Could not download audio from " + server.url() + "/missing/clip.wav: HTTP 404", e.getMessage());
        assertEquals(1, downloads.size()); // no retries
        assertEquals(0, server.count());   // no API request
    }

    @Test
    void oversizeDownloadsAreRefused() {
        LittleVoice lv = client();
        LittleVoiceException declared = assertThrows(LittleVoiceException.class,
                () -> lv.phonemes(server.url() + "/huge-declared/big.wav"));
        assertFalse(declared instanceof ApiException);
        assertTrue(declared.getMessage().endsWith("larger than 50 MB"), declared.getMessage());

        LittleVoiceException streamed = assertThrows(LittleVoiceException.class,
                () -> lv.phonemes(server.url() + "/huge-chunked/big.wav"));
        assertFalse(streamed instanceof ApiException);
        assertTrue(streamed.getMessage().endsWith("larger than 50 MB"), streamed.getMessage());
        assertEquals(0, server.count());
    }

    @Test
    void connectionFailureIsAConnectionException() throws IOException {
        int port;
        try (java.net.ServerSocket s = new java.net.ServerSocket(0)) {
            port = s.getLocalPort();
        }
        ApiConnectionException e = assertThrows(ApiConnectionException.class,
                () -> client().transcribe("http://127.0.0.1:" + port + "/clip.wav"));
        assertTrue(e.getMessage().startsWith("Could not download audio from http://127.0.0.1:" + port + "/clip.wav: "),
                e.getMessage());
    }

    @Test
    void retriesResendTheDownloadedBytesWithoutDownloadingAgain() {
        server.reply(503, "{\"error\":{\"code\":\"loading\",\"message\":\"x\"}}").reply(200, Fixtures.SCORE_MINIMAL);
        client().score(server.url() + "/files/ship.wav", "ship");
        assertEquals(1, downloads.size());
        assertEquals(2, server.count());
        assertTrue(server.last().bodyText().contains("RIFF....WAVEfake"));
    }

    @Test
    void badUrlsAreArgumentErrors() {
        assertThrows(IllegalArgumentException.class, () -> PhonemesRequest.builder().audio(URI.create("ftp://host/a.wav")));
        assertThrows(IllegalArgumentException.class, () -> PhonemesRequest.builder().audio(URI.create("file:///tmp/a.wav")));
        assertThrows(IllegalArgumentException.class, () -> PhonemesRequest.builder().audio("https://"));
        assertThrows(IllegalArgumentException.class,
                () -> PhonemesRequest.builder().audio(AUDIO).audio(URI.create("https://example.com/a.wav")).build());
    }

    // ---- plain score option names --------------------------------------------------------------

    private FakeServer.Recorded scoreWith(java.util.function.UnaryOperator<ScoreRequest.Builder> options) {
        server.reply(200, Fixtures.SCORE_MINIMAL);
        client().score(options.apply(ScoreRequest.builder().audio(AUDIO).text("ship")).build());
        return server.last();
    }

    @Test
    void newNamesSendTheSameWireFields() {
        FakeServer.Recorded r = scoreWith(b -> b.scores(true));
        assertEquals("gop", r.field("mode"));
        assertNull(r.field("gop_threshold"));

        r = scoreWith(b -> b.scores(false).allowedErrors(1));
        assertEquals("match", r.field("mode"));
        assertEquals("1", r.field("tolerance"));

        r = scoreWith(b -> b.scores(true).passScore(70));
        assertEquals("gop", r.field("mode"));
        assertEquals("70", r.field("gop_threshold"));
        assertNull(r.field("scores"));
        assertNull(r.field("pass_score"));
        assertNull(r.field("allowed_errors"));
    }

    @Test
    void passScoreTurnsScoresOn() {
        FakeServer.Recorded r = scoreWith(b -> b.passScore(60.5));
        assertEquals("gop", r.field("mode"));
        assertEquals("60.5", r.field("gop_threshold"));

        r = scoreWith(b -> b.mode(ScoreModes.GOP).passScore(60));
        assertEquals("gop", r.field("mode"));

        // The old name alone keeps its old behaviour: no mode is sent.
        r = scoreWith(b -> b.gopThreshold(60));
        assertNull(r.field("mode"));
        assertEquals("60", r.field("gop_threshold"));
    }

    @Test
    void sameValueUnderBothNamesIsFine() {
        FakeServer.Recorded r = scoreWith(b -> b.scores(true).mode("gop").passScore(40).gopThreshold(40)
                .allowedErrors(2).tolerance(2));
        assertEquals("gop", r.field("mode"));
        assertEquals("40", r.field("gop_threshold"));
        assertEquals("2", r.field("tolerance"));
        r = scoreWith(b -> b.scores(false).mode("match"));
        assertEquals("match", r.field("mode"));
    }

    @Test
    void conflictsAreArgumentErrorsBeforeAnyRequest() {
        ScoreRequest.Builder base = ScoreRequest.builder().audio(AUDIO).text("ship");
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).text("ship").scores(true).mode("match").build());
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).text("ship").scores(false).mode("gop").build());
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).text("ship").passScore(50).gopThreshold(60).build());
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).text("ship").allowedErrors(1).tolerance(0).build());
        IllegalArgumentException off = assertThrows(IllegalArgumentException.class,
                () -> ScoreRequest.builder().audio(AUDIO).text("ship").scores(false).passScore(50).build());
        assertTrue(off.getMessage().contains("scores(false)"), off.getMessage());
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).text("ship").mode("match").passScore(50).build());
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).text("ship").passScore(0).build());
        assertThrows(IllegalArgumentException.class, () -> ScoreRequest.builder().audio(AUDIO).text("ship").passScore(100.5).build());
        IllegalArgumentException negative = assertThrows(IllegalArgumentException.class,
                () -> ScoreRequest.builder().audio(AUDIO).text("ship").allowedErrors(-1).build());
        assertTrue(negative.getMessage().startsWith("allowedErrors"), negative.getMessage());
        assertInstanceOf(ScoreRequest.class, base.passScore(100).build());
        assertEquals(0, server.count());
    }

    // ---- bundled samples -----------------------------------------------------------------------

    private static String sha1(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes));
    }

    @Test
    void samplesAreTheRightRecordings() throws NoSuchAlgorithmException {
        Samples.WordSample word = Samples.word();
        assertEquals("0317bd6dbc4d525479087f413bc9bf2867beae22", sha1(word.audio()));
        assertEquals(2593, word.audio().length);
        assertEquals("word.ogg", word.filename());
        assertEquals("ship red", word.text());

        Samples.ReadingSample reading = Samples.reading();
        assertEquals("86f334dcd52f27874260827431e9d3b4c6560b3b", sha1(reading.audio()));
        assertEquals("reading.ogg", reading.filename());
        assertEquals("The cat sat on the mat. It was a sunny day, so the cat went to sleep in the sun.", reading.passage());

        Samples.ExplanationSample explanation = Samples.explanation();
        assertEquals("021f5dbb97e360f1b0525b98eff273c0a0fcf8f6", sha1(explanation.audio()));
        assertEquals("explanation.ogg", explanation.filename());
        assertEquals("How did you solve 23 + 18?", explanation.prompt());
        assertEquals(List.of("tens", "regroup", "because"), explanation.keyTerms());
    }

    @Test
    void sampleBytesAreAFreshCopyEachTime() {
        byte[] first = Samples.word().audio();
        byte[] copy = first.clone();
        first[0] = 0;
        assertArrayEquals(copy, Samples.word().audio());
    }

    @Test
    void sampleScoresInOneLine() {
        server.reply(200, Fixtures.SCORE_MINIMAL);
        client().score(Samples.word().audio(), Samples.word().text());
        FakeServer.Recorded r = server.last();
        assertEquals("ship red", r.field("text"));
        assertTrue(audioPart(r).contains("OggS"));
    }
}
