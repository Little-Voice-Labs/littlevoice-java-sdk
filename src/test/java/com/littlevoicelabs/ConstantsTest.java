package com.littlevoicelabs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConstantsTest {
    private static final byte[] AUDIO = "RIFF....WAVEfake".getBytes(StandardCharsets.ISO_8859_1);

    private FakeServer server;

    @BeforeEach
    void start() throws IOException {
        server = new FakeServer();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    private LittleVoice client() {
        return LittleVoice.builder().baseUrl(server.url()).maxRetries(0).build();
    }

    // The constants must equal the strings the server sends: pin every one.
    @Test
    void valuesMatchTheWire() {
        assertEquals(List.of("match", "gop"), List.of(ScoreModes.MATCH, ScoreModes.GOP));
        assertEquals(ScoreModes.MATCH, ScoreRequest.MODE_MATCH);
        assertEquals(ScoreModes.GOP, ScoreRequest.MODE_GOP);
        assertEquals(
                List.of("correct", "substitution", "omission", "self_correction", "not_reached", "possible_misread"),
                List.of(ReadWordResults.CORRECT, ReadWordResults.SUBSTITUTION, ReadWordResults.OMISSION,
                        ReadWordResults.SELF_CORRECTION, ReadWordResults.NOT_REACHED, ReadWordResults.POSSIBLE_MISREAD));
        assertEquals(List.of("insertion", "repetition"), List.of(InsertionTypes.INSERTION, InsertionTypes.REPETITION));
        assertEquals(
                List.of("noisy_audio", "forced_chunk_cut", "no_words_recognised", "self_correction_heuristic",
                        "possible_misread", "no_timing"),
                List.of(ReadFlags.NOISY_AUDIO, ReadFlags.FORCED_CHUNK_CUT, ReadFlags.NO_WORDS_RECOGNISED,
                        ReadFlags.SELF_CORRECTION_HEURISTIC, ReadFlags.POSSIBLE_MISREAD, ReadFlags.NO_TIMING));
        assertEquals(List.of("repeat", "restart"), List.of(SelfCorrectionTypes.REPEAT, SelfCorrectionTypes.RESTART));
        assertEquals(List.of("noisy_audio", "forced_chunk_cut", "no_words_recognised", "confidence_unavailable"),
                List.of(ExplainFlags.NOISY_AUDIO, ExplainFlags.FORCED_CHUNK_CUT, ExplainFlags.NO_WORDS_RECOGNISED,
                        ExplainFlags.CONFIDENCE_UNAVAILABLE));
        assertEquals(List.of("substitution", "deletion", "insertion"),
                List.of(PhoneErrorTypes.SUBSTITUTION, PhoneErrorTypes.DELETION, PhoneErrorTypes.INSERTION));
        assertEquals(List.of("match", "substitution", "deletion", "insertion"),
                List.of(AlignmentOpTypes.MATCH, AlignmentOpTypes.SUBSTITUTION, AlignmentOpTypes.DELETION,
                        AlignmentOpTypes.INSERTION));
        assertEquals(List.of("ok", "loading", "error"),
                List.of(HealthStatuses.OK, HealthStatuses.LOADING, HealthStatuses.ERROR));
        assertEquals(List.of("warming", "warm", "skipped"),
                List.of(WarmupStatuses.WARMING, WarmupStatuses.WARM, WarmupStatuses.SKIPPED));
        assertEquals(List.of("open", "payment_pending", "paid", "failed", "expired"),
                List.of(PurchaseStatuses.OPEN, PurchaseStatuses.PAYMENT_PENDING, PurchaseStatuses.PAID,
                        PurchaseStatuses.FAILED, PurchaseStatuses.EXPIRED));
        assertEquals(List.of("up", "down", "configured"),
                List.of(WordServiceStatuses.UP, WordServiceStatuses.DOWN, WordServiceStatuses.CONFIGURED));
        assertEquals(
                List.of("invalid_api_key", "insufficient_minutes", "account_suspended", "rate_limited",
                        "too_many_concurrent", "daily_passage_limit", "audio_too_long", "audio_too_short",
                        "unsupported_format", "no_speech", "bad_ipa", "bad_request", "invalid_request", "unknown_pack",
                        "unknown_offer", "billing_unavailable", "pricing_unavailable", "word_service_unavailable",
                        "service_unavailable", "model_not_loaded", "not_found", "http_error"),
                List.of(ErrorCodes.INVALID_API_KEY, ErrorCodes.INSUFFICIENT_MINUTES, ErrorCodes.ACCOUNT_SUSPENDED,
                        ErrorCodes.RATE_LIMITED, ErrorCodes.TOO_MANY_CONCURRENT, ErrorCodes.DAILY_PASSAGE_LIMIT,
                        ErrorCodes.AUDIO_TOO_LONG, ErrorCodes.AUDIO_TOO_SHORT, ErrorCodes.UNSUPPORTED_FORMAT,
                        ErrorCodes.NO_SPEECH, ErrorCodes.BAD_IPA, ErrorCodes.BAD_REQUEST, ErrorCodes.INVALID_REQUEST,
                        ErrorCodes.UNKNOWN_PACK, ErrorCodes.UNKNOWN_OFFER, ErrorCodes.BILLING_UNAVAILABLE,
                        ErrorCodes.PRICING_UNAVAILABLE,
                        ErrorCodes.WORD_SERVICE_UNAVAILABLE, ErrorCodes.SERVICE_UNAVAILABLE,
                        ErrorCodes.MODEL_NOT_LOADED, ErrorCodes.NOT_FOUND, ErrorCodes.HTTP_ERROR));
    }

    @Test
    void modeConstantIsSentAsIs() {
        server.reply(200, Fixtures.SCORE_MINIMAL);
        client().score(ScoreRequest.builder().audio(AUDIO).text("ship").mode(ScoreModes.GOP).build());
        assertEquals("gop", server.last().field("mode"));
    }

    @Test
    void parsedReadValuesCompareWithTheConstants() {
        server.reply(200, Fixtures.READ);
        ReadResult r = client().read(ReadRequest.builder().audio(AUDIO).passage("Sam has a dog").build());
        assertEquals(ReadWordResults.CORRECT, r.words().get(0).result());
        assertEquals(ReadWordResults.POSSIBLE_MISREAD, r.words().get(1).result());
        assertEquals(ReadWordResults.SUBSTITUTION, r.words().get(2).result());
        assertEquals(InsertionTypes.INSERTION, r.insertions().get(0).type());
        assertTrue(r.flags().contains(ReadFlags.NOISY_AUDIO));
        // A value a newer server adds still parses; it just matches no constant.
        assertFalse(List.of(ReadWordResults.CORRECT, ReadWordResults.SUBSTITUTION, ReadWordResults.OMISSION,
                ReadWordResults.SELF_CORRECTION, ReadWordResults.NOT_REACHED, ReadWordResults.POSSIBLE_MISREAD)
                .contains(r.words().get(3).result()));
    }

    @Test
    void parsedExplainValuesCompareWithTheConstants() {
        server.reply(200, Fixtures.EXPLAIN);
        ExplainResult r = client().explain(AUDIO);
        assertEquals(SelfCorrectionTypes.REPEAT, r.selfCorrections().get(0).type());
        assertEquals(SelfCorrectionTypes.RESTART, r.selfCorrections().get(1).type());
        assertTrue(r.flags().contains(ExplainFlags.NOISY_AUDIO));
        assertTrue(r.flags().contains(ExplainFlags.CONFIDENCE_UNAVAILABLE));
        assertFalse(List.of(SelfCorrectionTypes.REPEAT, SelfCorrectionTypes.RESTART)
                .contains(r.selfCorrections().get(2).type()));
    }

    @Test
    void parsedPurchaseStatusesCompareWithTheConstants() {
        server.reply(200, Fixtures.PURCHASES);
        PurchasesResult r = client().purchases();
        assertEquals(PurchaseStatuses.PAYMENT_PENDING, r.purchases().get(0).status());
        assertEquals(PurchaseStatuses.PAID, r.purchases().get(1).status());
    }

    @Test
    void errorCodeCanBeMatchedWithAConstant() {
        server.reply(422, Fixtures.error("no_speech", "No speech was found in the audio.", null));
        ApiException e = assertThrows(ApiException.class,
                () -> client().score(ScoreRequest.builder().audio(AUDIO).text("ship").build()));
        assertEquals(ErrorCodes.NO_SPEECH, e.getCode());
    }
}
