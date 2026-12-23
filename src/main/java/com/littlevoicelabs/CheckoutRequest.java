package com.littlevoicelabs;

/**
 * A {@code POST /v1/checkout} request: one pack or one custom offer. Make one with
 * {@link #pack(String)} or {@link #offer(String)}.
 */
public final class CheckoutRequest {
    final String pack;
    final String offer;

    private CheckoutRequest(String pack, String offer) {
        this.pack = pack;
        this.offer = offer;
    }

    /**
     * Buys a pack.
     *
     * @param code a pack code from {@link LittleVoice#pricing()}, e.g. "starter"
     * @return the request
     * @throws IllegalArgumentException if the code is null or blank
     */
    public static CheckoutRequest pack(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("checkout needs a non-empty pack code");
        }
        return new CheckoutRequest(code, null);
    }

    /**
     * Buys one of your custom offers.
     *
     * @param id an offer id from {@link LittleVoice#offers()}
     * @return the request
     * @throws IllegalArgumentException if the id is null or blank
     */
    public static CheckoutRequest offer(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("checkout needs a non-empty offer id");
        }
        return new CheckoutRequest(null, id);
    }
}
