package com.littlevoicelabs;

/**
 * Which model produced a result.
 *
 * @param id       the model id
 * @param revision the model revision
 */
public record ModelInfo(String id, String revision) {}
