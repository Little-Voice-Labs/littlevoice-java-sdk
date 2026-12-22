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
    @EnabledIfEnvironmentVariable(named = "LITTLEVOICE_LIVE_READ", matches = "1")
    void read() {
        Samples.ReadingSample sample = Samples.reading();
        ReadResult r = client().read(sample.audio(), sample.passage());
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
