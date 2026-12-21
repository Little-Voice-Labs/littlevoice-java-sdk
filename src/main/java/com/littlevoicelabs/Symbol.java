package com.littlevoicelabs;

/**
 * One IPA symbol the model heard, with its time span in seconds.
 *
 * @param symbol the IPA symbol
 * @param start  start time in seconds
 * @param end    end time in seconds
 */
public record Symbol(String symbol, double start, double end) {}
