package com.littlevoicelabs;

import java.util.List;

/**
 * The fillers of an {@link ExplainResult}.
 *
 * @param count       how many fillers were found
 * @param words       the filler words said, in order (never null)
 * @param inferred    fillers inferred but not written by the word model (never null)
 * @param approximate whether the count is approximate
 */
public record Fillers(int count, List<String> words, List<InferredFiller> inferred, boolean approximate) {
    /** Normalises absent lists to empty ones. */
    public Fillers {
        words = Nulls.list(words);
        inferred = Nulls.list(inferred);
    }
}
