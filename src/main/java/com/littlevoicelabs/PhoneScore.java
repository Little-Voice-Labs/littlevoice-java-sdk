package com.littlevoicelabs;

/**
 * A 0-100 goodness-of-pronunciation score for one sound (gop mode only).
 *
 * @param phone the expected sound
 * @param score its score, 0-100
 */
public record PhoneScore(String phone, int score) {}
