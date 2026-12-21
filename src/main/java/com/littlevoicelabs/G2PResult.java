package com.littlevoicelabs;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Result of {@code GET /v1/g2p}: the expected IPA for some text, as the scorer compares it.
 *
 * @param model              the phonetic model
 * @param littlevoiceVersion server version
 * @param text               the text looked up
 * @param expectedIpa        expected IPA (first variant of each word)
 * @param words              per-word pronunciations (never null)
 * @param usage              usage report, or null on a keyless server
 * @param raw                the raw JSON body
 */
public record G2PResult(
        ModelInfo model,
        String littlevoiceVersion,
        String text,
        String expectedIpa,
        List<G2PWord> words,
        Usage usage,
        JsonNode raw) {
    /** Normalises absent lists to empty ones. */
    public G2PResult {
        words = Nulls.list(words);
    }
}
