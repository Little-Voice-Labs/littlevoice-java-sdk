package com.littlevoicelabs;

/**
 * A silence at least {@link ExplainTiming#pauseThresholdMs()} long.
 *
 * @param start      start time in seconds
 * @param end        end time in seconds
 * @param durationS  length in seconds
 * @param afterWord  index of the word before the pause, or null
 * @param beforeWord index of the word after the pause, or null
 */
public record Pause(double start, double end, double durationS, Integer afterWord, Integer beforeWord) {}
