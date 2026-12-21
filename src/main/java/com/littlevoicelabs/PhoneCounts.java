package com.littlevoicelabs;

/**
 * Sound counts behind the phone error rate.
 *
 * @param expectedPhones number of expected sounds
 * @param substitutions  number of substituted sounds
 * @param deletions      number of deleted sounds
 * @param insertions     number of inserted sounds
 */
public record PhoneCounts(int expectedPhones, int substitutions, int deletions, int insertions) {}
