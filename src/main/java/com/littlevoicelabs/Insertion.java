package com.littlevoicelabs;

/**
 * Words the reader added that are not in the passage.
 *
 * @param afterIndex index of the passage word they came after (-1 = before the first word)
 * @param said       what was said
 * @param type       "insertion" or "repetition": see {@link InsertionTypes}
 * @param start      start time in seconds, or null
 * @param end        end time in seconds, or null
 */
public record Insertion(int afterIndex, String said, String type, Double start, Double end) {}
