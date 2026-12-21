package com.littlevoicelabs;

/** A {@code POST /v1/transcribe} request. Build with {@link #builder()}. */
public final class TranscribeRequest {
    final Audio audio;

    private TranscribeRequest(Builder b) {
        this.audio = b.buildAudio();
    }

    /** @return a new builder */
    public static Builder builder() {
        return new Builder();
    }

    /** Builds a {@link TranscribeRequest}. */
    public static final class Builder extends Audio.Builder<Builder> {
        private Builder() {}

        /**
         * Reads the audio and builds the request.
         *
         * @return the request
         * @throws IllegalArgumentException if no audio was given
         */
        public TranscribeRequest build() {
            return new TranscribeRequest(this);
        }
    }
}
