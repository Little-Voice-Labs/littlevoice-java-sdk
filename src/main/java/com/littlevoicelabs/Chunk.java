package com.littlevoicelabs;

/**
 * One chunk of audio the word model transcribed.
 *
 * @param index     chunk index
 * @param start     start time in seconds
 * @param end       end time in seconds
 * @param forcedCut whether the chunk was cut at a maximum length rather than a pause
 * @param text      the words heard in the chunk
 */
public record Chunk(int index, double start, double end, boolean forcedCut, String text) {}
