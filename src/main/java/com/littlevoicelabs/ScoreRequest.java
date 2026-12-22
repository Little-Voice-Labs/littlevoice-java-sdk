package com.littlevoicelabs;

/**
 * A {@code POST /v1/score} request. Give {@code text} or {@code expectedIpa} (or both; the IPA wins).
 * Optional fields left unset are not sent, so the server defaults apply.
 *
 * <pre>{@code
 * ScoreRequest.builder().audio("ship.wav").text("ship").scores(true).build();
 * }</pre>
 *
 * <p>{@link Builder#scores(boolean)}, {@link Builder#passScore(double)} and
 * {@link Builder#allowedErrors(int)} are the plain names for the older {@code mode},
 * {@code gopThreshold} and {@code tolerance}, which still work. Giving a new name and its old
 * name with different values throws {@link IllegalArgumentException}.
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
        if (b.allowedErrors != null && b.tolerance != null && !b.allowedErrors.equals(b.tolerance)) {
            throw new IllegalArgumentException("allowedErrors and tolerance are the same setting; give one, "
                    + "or the same value for both (got " + b.allowedErrors + " and " + b.tolerance + ")");
        }
        if (b.passScore != null && b.gopThreshold != null && !b.passScore.equals(b.gopThreshold)) {
            throw new IllegalArgumentException("passScore and gopThreshold are the same setting; give one, "
                    + "or the same value for both (got " + Multipart.format(b.passScore) + " and "
                    + Multipart.format(b.gopThreshold) + ")");
        }
        String scoresMode = b.scores == null ? null : (b.scores ? ScoreModes.GOP : ScoreModes.MATCH);
        if (scoresMode != null && b.mode != null && !scoresMode.equals(b.mode)) {
            throw new IllegalArgumentException("scores(" + b.scores + ") and mode(\"" + b.mode
                    + "\") disagree; give one (scores(true) is mode \"gop\", scores(false) is \"match\")");
        }
        String mode = scoresMode != null ? scoresMode : b.mode;
        if (b.passScore != null) {
            if (ScoreModes.MATCH.equals(mode)) {
                throw new IllegalArgumentException("passScore needs scores; it can't be used with "
                        + (b.scores != null ? "scores(false)" : "mode(\"match\")"));
            }
            if (mode == null) {
                mode = ScoreModes.GOP; // passScore turns scores on
            }
        }
        Integer tolerance = b.allowedErrors != null ? b.allowedErrors : b.tolerance;
        Double gopThreshold = b.passScore != null ? b.passScore : b.gopThreshold;
        if (tolerance != null && tolerance < 0) {
            throw new IllegalArgumentException((b.allowedErrors != null ? "allowedErrors" : "tolerance")
                    + " must be 0 or more");
        }
        if (gopThreshold != null && !(gopThreshold > 0 && gopThreshold <= 100)) {
            throw new IllegalArgumentException((b.passScore != null ? "passScore" : "gopThreshold")
                    + " must be above 0 and at most 100");
        }
        this.audio = b.buildAudio();
        this.text = b.text;
        this.expectedIpa = b.expectedIpa;
        this.tolerance = tolerance;
        this.mode = mode;
        this.gopThreshold = gopThreshold;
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
        private Boolean scores;
        private Double passScore;
        private Integer allowedErrors;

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
         * Add a 0-100 score for each word and each sound, plus {@code soundedLike} (sent as
         * {@code mode=gop}). {@code false} sends {@code mode=match}: sound errors only, the server
         * default.
         *
         * @param scores whether to score each word and sound
         * @return this builder
         */
        public Builder scores(boolean scores) {
            this.scores = scores;
            return this;
        }

        /**
         * With scores: a word scoring at least this is correct (above 0, at most 100; server
         * default 50). Turns scores on unless {@code scores(false)} or {@code mode("match")} was
         * given, which is an error. Sent as {@code gop_threshold}.
         *
         * @param passScore the pass mark, above 0 and at most 100
         * @return this builder
         */
        public Builder passScore(double passScore) {
            this.passScore = passScore;
            return this;
        }

        /**
         * Without scores: sound errors allowed per word before it is marked wrong (0 or more;
         * server default 0). Sent as {@code tolerance}.
         *
         * @param allowedErrors sound errors allowed per word, 0 or more
         * @return this builder
         */
        public Builder allowedErrors(int allowedErrors) {
            this.allowedErrors = allowedErrors;
            return this;
        }

        /**
         * Older name for {@link #allowedErrors(int)}; still supported.
         *
         * @param tolerance sound errors allowed per word before it is marked wrong (0 or more; server default 0)
         * @return this builder
         */
        public Builder tolerance(int tolerance) {
            this.tolerance = tolerance;
            return this;
        }

        /**
         * Older form of {@link #scores(boolean)}; still supported. {@link ScoreModes#GOP} is
         * {@code scores(true)} and {@link ScoreModes#MATCH} is {@code scores(false)}.
         *
         * @param mode {@link ScoreModes#MATCH} (server default) or {@link ScoreModes#GOP}
         * @return this builder
         */
        public Builder mode(String mode) {
            this.mode = mode;
            return this;
        }

        /**
         * Older name for {@link #passScore(double)}; still supported. Unlike {@code passScore} it
         * does not turn scores on by itself.
         *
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
         * @throws IllegalArgumentException if neither text nor expectedIpa is given, a value is out of
         *         range, a new option name and its older name disagree, or passScore is given with
         *         scores turned off
         */
        public ScoreRequest build() {
            return new ScoreRequest(this);
        }
    }
}
