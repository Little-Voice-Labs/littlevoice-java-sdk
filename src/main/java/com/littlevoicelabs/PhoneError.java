package com.littlevoicelabs;

/**
 * One sound error inside a scored word.
 *
 * @param type     "substitution", "deletion" or "insertion": see {@link PhoneErrorTypes}
 * @param expected the expected sound, or null for an insertion
 * @param heard    the sound heard, or null for a deletion
 * @param position the position of the sound within the word
 */
public record PhoneError(String type, String expected, String heard, int position) {}
