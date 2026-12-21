package com.littlevoicelabs;

/**
 * A rough audio quality estimate.
 *
 * @param snrDb         signal-to-noise ratio in dB, or null when it could not be measured
 * @param speechSeconds seconds of speech detected
 * @param noisy         whether the recording is noisy
 */
public record AudioQuality(Double snrDb, double speechSeconds, boolean noisy) {}
