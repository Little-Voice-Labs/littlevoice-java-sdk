package com.littlevoicelabs;

/** A {@code POST /v1/phonemes} request. Build with {@link #builder()}. */
public final class PhonemesRequest {
    final Audio audio;

    private PhonemesRequest(Builder b) {
        this.audio = b.buildAudio();
    }

    /** @return a new builder */
    public static Builder builder() {
        return new Builder();
    }

    /** Builds a {@link PhonemesRequest}. */
    public static final class Builder extends Audio.Builder<Builder> {
        private Builder() {}

        /**
         * Reads the audio and builds the request.
         *
         * @return the request
         * @throws IllegalArgumentException if no audio was given
         */
        public PhonemesRequest build() {
            return new PhonemesRequest(this);
        }
    }
}
