package com.littlevoicelabs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * Calls a real server. Skipped unless LITTLEVOICE_LIVE_BASE_URL is set. Clip paths default to the
 * littlevoice server repo checked out next to this one, and can be overridden with
 * LITTLEVOICE_LIVE_CLIP and LITTLEVOICE_LIVE_READ_CLIP. Read, transcribe and explain also need
 * LITTLEVOICE_LIVE_READ=1 (they use the word service).
 */
@EnabledIfEnvironmentVariable(named = "LITTLEVOICE_LIVE_BASE_URL", matches = ".+")
class LiveSmokeTest {
    private static final String PASSAGE = "Sam has a big brown dog. The dog likes to run in the park. "
            + "One day the dog ran after a red ball. Sam ran too, and they both fell in the grass.";

    private static LittleVoice client() {
        return LittleVoice.builder()
                .baseUrl(System.getenv("LITTLEVOICE_LIVE_BASE_URL"))
                .apiKey(System.getenv("LITTLEVOICE_API_KEY"))
                .build();
    }

    private static Path clip(String env, String fallback) {
        String path = System.getenv(env);
        return Path.of(path != null && !path.isBlank() ? path : fallback);
    }

    private static Path shipRed() {
        return clip("LITTLEVOICE_LIVE_CLIP", "../littlevoice/tests/fixtures/clips/ship_red.wav");
    }

    @Test
    void phonemes() {
        PhonemesResult r = client().phonemes(shipRed());
        assertFalse(r.heardIpa().isBlank());
        assertFalse(r.symbols().isEmpty());
        assertTrue(r.durationS() > 0);
    }

    @Test
    void scoreMatch() {
        ScoreResult r = client().score(ScoreRequest.builder().audio(shipRed()).text("ship red").build());
        assertEquals("match", r.mode());
        assertEquals(2, r.words().size());
        assertTrue(r.counts().expectedPhones() > 0);
    }

    @Test
    void scoreGop() {
        ScoreResult r = client().score(ScoreRequest.builder().audio(shipRed()).text("ship red").mode("gop").build());
        assertEquals("gop", r.mode());
        assertNotNull(r.gopThreshold());
        assertTrue(r.words().stream().anyMatch(w -> !w.phoneScores().isEmpty()));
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
    @EnabledIfEnvironmentVariable(named = "LITTLEVOICE_LIVE_READ", matches = "1")
    void read() {
        Path audio = clip("LITTLEVOICE_LIVE_READ_CLIP", "../littlevoice/harness/sets/planted/short_errors.wav");
        ReadResult r = client().read(ReadRequest.builder().audio(audio).passage(PASSAGE).build());
        assertEquals(33, r.passageWords());
        assertTrue(r.words().stream().anyMatch(w -> !"correct".equals(w.result())));
        assertFalse(r.insertions().isEmpty());
        assertNotNull(r.wordsCorrectPerMinute());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "LITTLEVOICE_LIVE_READ", matches = "1")
    void transcribe() {
        Path audio = clip("LITTLEVOICE_LIVE_READ_CLIP", "../littlevoice/harness/sets/planted/short_errors.wav");
        TranscribeResult r = client().transcribe(audio);
        assertTrue(r.text().contains("Sam has a big dog"), r.text());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "LITTLEVOICE_LIVE_READ", matches = "1")
    void explain() {
        Path audio = clip("LITTLEVOICE_LIVE_READ_CLIP", "../littlevoice/harness/sets/planted/short_errors.wav");
        ExplainResult r = client().explain(ExplainRequest.builder()
                .audio(audio)
                .prompt("What happened to Sam's dog?")
                .keyTerms(List.of("dog", "ball", "because"))
                .build());
        assertFalse(r.transcript().isBlank());
        assertFalse(r.words().isEmpty());
        assertEquals(List.of("dog", "ball", "because"), r.keyTerms().stream().map(KeyTerm::term).toList());
        assertTrue(r.keyTerms().get(0).said());
        assertEquals("What happened to Sam's dog?", r.prompt());
        assertTrue(r.timing().durationS() > 0);
    }
}
