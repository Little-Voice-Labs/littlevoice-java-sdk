package com.littlevoicelabs;

/**
 * A word the word model was unsure of.
 *
 * @param index      index of the word in {@link ExplainResult#words()}
 * @param word       the word
 * @param start      start time in seconds, or null
 * @param confidence the word model's confidence, 0 to 1
 */
public record LowConfidenceWord(int index, String word, Double start, double confidence) {}
