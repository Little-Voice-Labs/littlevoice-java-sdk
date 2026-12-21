package com.littlevoicelabs;

/**
 * One step of the expected-vs-heard alignment.
 *
 * @param type     "match", "substitution", "deletion" or "insertion": see {@link AlignmentOpTypes}
 * @param expected the expected sound, or null
 * @param heard    the sound heard, or null
 * @param word     index of the word this step belongs to
 * @param position position of the sound within the word
 * @param start    start time in seconds, or null
 * @param end      end time in seconds, or null
 */
public record AlignmentOp(String type, String expected, String heard, int word, int position, Double start, Double end) {}
