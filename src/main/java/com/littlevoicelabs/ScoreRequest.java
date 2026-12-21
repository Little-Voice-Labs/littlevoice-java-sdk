package com.littlevoicelabs;

/**
 * A {@code POST /v1/score} request. Give {@code text} or {@code expectedIpa} (or both; the IPA wins).
 * Optional fields left unset are not sent, so the server defaults apply.
 */
public final class ScoreRequest {
    /** Mode "match": count sound errors per word (the server default). Same as {@link ScoreModes#MATCH}. */
    public static final String MODE_MATCH = ScoreModes.MATCH;
    /** Mode "gop": also a 0-100 goodness-of-pronunciation score per word and sound. Same as {@link ScoreModes#GOP}. */
    public static final String MODE_GOP = ScoreModes.GOP;

    final Audio audio;
    final String text;
    final String expectedIpa;
    final Integer tolerance;
    final String mode;
    final Double gopThreshold;

    private ScoreRequest(Builder b) {
        if (blank(b.text) && blank(b.expectedIpa)) {
            throw new IllegalArgumentException("score needs text or expectedIpa");
        }
        if (b.tolerance != null && b.tolerance < 0) {
            throw new IllegalArgumentException("tolerance must be 0 or more");
        }
        if (b.gopThreshold != null && !(b.gopThreshold > 0 && b.gopThreshold <= 100)) {
            throw new IllegalArgumentException("gopThreshold must be above 0 and at most 100");
        }
        this.audio = b.buildAudio();
        this.text = b.text;
        this.expectedIpa = b.expectedIpa;
        this.tolerance = b.tolerance;
        this.mode = b.mode;
        this.gopThreshold = b.gopThreshold;
    }

    static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    /** @return a new builder */
    public static Builder builder() {
        return new Builder();
    }

    /** Builds a {@link ScoreRequest}. */
    public static final class Builder extends Audio.Builder<Builder> {
        private String text;
        private String expectedIpa;
        private Integer tolerance;
        private String mode;
        private Double gopThreshold;

        private Builder() {}

        /**
         * @param text the words the child was meant to say
         * @return this builder
         */
        public Builder text(String text) {
            this.text = text;
            return this;
        }

        /**
         * @param expectedIpa the expected IPA; overrides the text lookup
         * @return this builder
         */
        public Builder expectedIpa(String expectedIpa) {
            this.expectedIpa = expectedIpa;
            return this;
        }

        /**
         * @param tolerance sound errors allowed per word before it is marked wrong (0 or more; server default 0)
         * @return this builder
         */
        public Builder tolerance(int tolerance) {
            this.tolerance = tolerance;
            return this;
        }

        /**
         * @param mode {@link ScoreModes#MATCH} (server default) or {@link ScoreModes#GOP}
         * @return this builder
         */
        public Builder mode(String mode) {
            this.mode = mode;
            return this;
        }

        /**
         * @param gopThreshold gop mode: a word scoring at least this (above 0, at most 100; server default 50) is correct
         * @return this builder
         */
        public Builder gopThreshold(double gopThreshold) {
            this.gopThreshold = gopThreshold;
            return this;
        }

        /**
         * Validates the arguments, reads the audio and builds the request.
         *
         * @return the request
         * @throws IllegalArgumentException if neither text nor expectedIpa is given, or a value is out of range
         */
        public ScoreRequest build() {
            return new ScoreRequest(this);
        }
    }
}
