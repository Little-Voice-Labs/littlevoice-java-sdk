package com.littlevoicelabs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * Calls a real server with the bundled samples. Skipped unless LITTLEVOICE_LIVE_BASE_URL is set.
 * Read, transcribe and explain also need LITTLEVOICE_LIVE_READ=1 (they use the word service).
 */
@EnabledIfEnvironmentVariable(named = "LITTLEVOICE_LIVE_BASE_URL", matches = ".+")
class LiveSmokeTest {
    private static LittleVoice client() {
        return LittleVoice.builder()
                .baseUrl(System.getenv("LITTLEVOICE_LIVE_BASE_URL"))
                .apiKey(System.getenv("LITTLEVOICE_API_KEY"))
                .build();
    }

    @Test
    void phonemes() {
        PhonemesResult r = client().phonemes(Samples.word().audio());
        assertFalse(r.heardIpa().isBlank());
        assertFalse(r.symbols().isEmpty());
        assertTrue(r.durationS() > 0);
    }

    @Test
    void scoreMatch() {
        ScoreResult r = client().score(Samples.word().audio(), Samples.word().text());
        assertEquals(ScoreModes.MATCH, r.mode());
        assertEquals(2, r.words().size());
        assertTrue(r.counts().expectedPhones() > 0);
    }

    @Test
    void scoreWithScores() {
        Samples.WordSample sample = Samples.word();
        ScoreResult r = client().score(ScoreRequest.builder()
                .audio(sample.audio(), sample.filename()).text(sample.text()).scores(true).build());
        assertEquals(ScoreModes.GOP, r.mode());
        assertNotNull(r.gopThreshold());
        assertEquals(2, r.words().size());
        assertTrue(r.words().stream().allMatch(ScoredWord::correct), r.raw().toString());
        assertTrue(r.words().stream().allMatch(w -> !w.phoneScores().isEmpty()));
    }

    @Test
    void g2p() {
        G2PResult r = client().g2p("ship red");
        assertEquals(2, r.words().size());
        assertFalse(r.expectedIpa().isBlank());
    }

    @Test
    void health() {
        assertNotNull(client().health().status());
    }

    @Test
    void warmup() {
        String status = client().warmup().status();
        assertTrue(java.util.List.of(WarmupStatuses.WARMING, WarmupStatuses.WARM, WarmupStatuses.SKIPPED)
                .contains(status), status);
        System.out.println("warmup status: " + status);
    }

    @Test
    void pricingNeedsNoKey() {
        PricingResult p = LittleVoice.builder()
                .baseUrl(System.getenv("LITTLEVOICE_LIVE_BASE_URL")).apiKey(null).build().pricing();
        assertFalse(p.packs().isEmpty());
        assertNotNull(p.currency());
        assertTrue(p.packs().stream().allMatch(pack -> new java.math.BigDecimal(pack.rateUsdPerMinute()).signum() > 0));
        System.out.println("pricing: " + p.packs().size() + " packs, " + p.freeMinutes() + " free minutes");
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "LITTLEVOICE_API_KEY", matches = ".+")
    void offers() {
        OffersResult r = client().offers();
        assertNotNull(r.usage());
        System.out.println("offers: " + r.offers().size());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "LITTLEVOICE_API_KEY", matches = ".+")
    void purchases() {
        PurchasesResult r = client().purchases();
        assertNotNull(r.usage());
        System.out.println("purchases: " + r.purchases().size());
    }

    /**
     * Opt-in: also needs LITTLEVOICE_LIVE_CHECKOUT=1. Production can't sell minutes yet, so the
     * server refuses before creating anything; once Stripe is switched on this would open a real
     * checkout session, so set it only against a server that can't sell minutes.
     */
    @Test
    @EnabledIfEnvironmentVariable(named = "LITTLEVOICE_LIVE_CHECKOUT", matches = "1")
    void checkoutIsUnavailableAndNotRetried() {
        int[] sends = {0};
        java.net.http.HttpClient real = java.net.http.HttpClient.newBuilder()
                .followRedirects(java.net.http.HttpClient.Redirect.NORMAL).build();
        LittleVoice lv = LittleVoice.builder()
                .baseUrl(System.getenv("LITTLEVOICE_LIVE_BASE_URL"))
                .apiKey(System.getenv("LITTLEVOICE_API_KEY"))
                .httpClient(new CountingHttpClient(real, sends))
                .build();
        ApiException e = org.junit.jupiter.api.Assertions.assertThrows(ApiException.class,
                () -> lv.checkout(CheckoutRequest.pack("starter")));
        assertEquals(ErrorCodes.BILLING_UNAVAILABLE, e.getCode());
        assertEquals(503, e.getStatus());
        assertEquals(1, sends[0]);
        System.out.println("checkout: " + e);
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "LITTLEVOICE_LIVE_READ", matches = "1")
    void read() {
        Samples.ReadingSample sample = Samples.reading();
        ReadResult r = client().read(sample.audio(), sample.passage());
        assertEquals(sample.passage(), r.passage());
        assertEquals(20, r.passageWords());
        assertTrue(r.words().stream().anyMatch(w -> "mat".equals(w.word())
                && ReadWordResults.SUBSTITUTION.equals(w.result())
                && w.said() != null && w.said().toLowerCase(java.util.Locale.ROOT).contains("hat")),
                r.raw().toString());
        assertNotNull(r.wordsCorrectPerMinute());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "LITTLEVOICE_LIVE_READ", matches = "1")
    void transcribe() {
        TranscribeResult r = client().transcribe(Samples.reading().audio());
        assertTrue(r.text().toLowerCase(java.util.Locale.ROOT).contains("sunny day"), r.text());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "LITTLEVOICE_LIVE_READ", matches = "1")
    void explain() {
        Samples.ExplanationSample sample = Samples.explanation();
        ExplainResult r = client().explain(ExplainRequest.builder()
                .audio(sample.audio(), sample.filename())
                .prompt(sample.prompt())
                .keyTerms(sample.keyTerms())
                .build());
        assertFalse(r.transcript().isBlank());
        assertEquals(sample.keyTerms(), r.keyTerms().stream().map(KeyTerm::term).toList());
        assertTrue(r.keyTerms().stream().allMatch(KeyTerm::said), r.raw().toString());
        assertEquals(sample.prompt(), r.prompt());
        assertTrue(r.timing().durationS() > 0);
    }
}
