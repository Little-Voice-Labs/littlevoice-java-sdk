package com.littlevoicelabs;

import java.util.List;

/**
 * The pronunciations of one word.
 *
 * @param word   the word
 * @param ipa    its IPA variants, preferred first (never null)
 * @param source where the pronunciation came from
 */
public record G2PWord(String word, List<String> ipa, String source) {
    /** Normalises an absent list to an empty one. */
    public G2PWord {
        ipa = Nulls.list(ipa);
    }
}
