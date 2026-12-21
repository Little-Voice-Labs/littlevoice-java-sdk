package com.littlevoicelabs;

/**
 * A filler that was probably said but that the word model did not write.
 *
 * @param beforeWord index of the word it came before
 * @param at         its time in seconds, or null
 */
public record InferredFiller(int beforeWord, Double at) {}
