package com.littlevoicelabs;

/** A {@code POST /v1/read} request: a recording of a child reading a passage (up to 2 minutes). */
public final class ReadRequest {
    final Audio audio;
    final String passage;
    final Double misreadThreshold;

    private ReadRequest(Builder b) {
        if (ScoreRequest.blank(b.passage)) {
            throw new IllegalArgumentException("read needs a non-empty passage");
        }
        if (b.misreadThreshold != null && !(b.misreadThreshold > 0 && b.misreadThreshold <= 100)) {
            throw new IllegalArgumentException("misreadThreshold must be above 0 and at most 100");
        }
        this.audio = b.buildAudio();
        this.passage = b.passage;
        this.misreadThreshold = b.misreadThreshold;
    }

    /** @return a new builder */
    public static Builder builder() {
        return new Builder();
    }

    /** Builds a {@link ReadRequest}. */
    public static final class Builder extends Audio.Builder<Builder> {
        private String passage;
        private Double misreadThreshold;

        private Builder() {}

        /**
         * @param passage the passage the child read (required)
         * @return this builder
         */
        public Builder passage(String passage) {
            this.passage = passage;
            return this;
        }

        /**
         * @param misreadThreshold score (above 0, at most 100) below which a "correct" word is flagged possible_misread
         * @return this builder
         */
        public Builder misreadThreshold(double misreadThreshold) {
            this.misreadThreshold = misreadThreshold;
            return this;
        }

        /**
         * Validates the arguments, reads the audio and builds the request.
         *
         * @return the request
         * @throws IllegalArgumentException if the passage is empty or a value is out of range
         */
        public ReadRequest build() {
            return new ReadRequest(this);
        }
    }
}
