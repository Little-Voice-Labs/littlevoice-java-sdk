package com.littlevoicelabs;

/**
 * The models behind a passage reading or transcript.
 *
 * @param word     the word model, or null
 * @param phonetic the phonetic model, or null
 */
public record ReadModels(ModelInfo word, ModelInfo phonetic) {}
