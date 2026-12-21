package com.littlevoicelabs;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A {@code POST /v1/explain} request: a recording of a child explaining their thinking (up to 2
 * minutes). Only the audio is required. Optional fields left unset are not sent, so the server
 * defaults apply.
 */
public final class ExplainRequest {
    final Audio audio;
    final String prompt;
    final List<String> keyTerms;
    final Integer pauseThresholdMs;
    final Boolean countLikeAsFiller;

    private ExplainRequest(Builder b) {
        if (b.pauseThresholdMs != null && (b.pauseThresholdMs < 200 || b.pauseThresholdMs > 5000)) {
            throw new IllegalArgumentException("pauseThresholdMs must be from 200 to 5000");
        }
        this.audio = b.buildAudio();
        this.prompt = b.prompt;
        this.keyTerms = b.keyTerms == null ? null : List.copyOf(b.keyTerms);
        this.pauseThresholdMs = b.pauseThresholdMs;
        this.countLikeAsFiller = b.countLikeAsFiller;
    }

    /** @return a new builder */
    public static Builder builder() {
        return new Builder();
    }

    /** Builds an {@link ExplainRequest}. */
    public static final class Builder extends Audio.Builder<Builder> {
        private String prompt;
        private List<String> keyTerms;
        private Integer pauseThresholdMs;
        private Boolean countLikeAsFiller;

        private Builder() {}

        /**
         * The question the child was asked (at most 2000 characters). Returned as
         * {@link ExplainResult#prompt()}; never used for transcription.
         *
         * @param prompt the question, or null to send none
         * @return this builder
         */
        public Builder prompt(String prompt) {
            this.prompt = prompt;
            return this;
        }

        /**
         * Words or short phrases to look for (at most 50, each at most 6 words / 60 characters).
         * They are sent as one {@code key_terms} form field holding a JSON list, so a term may contain a comma. Replaces any terms set before.
         *
         * @param keyTerms the terms, or null to send none
         * @return this builder
         * @throws NullPointerException if a term is null
         */
        public Builder keyTerms(List<String> keyTerms) {
            if (keyTerms == null) {
                this.keyTerms = null;
            } else {
                List<String> copy = new ArrayList<>(keyTerms.size());
                for (String term : keyTerms) {
                    copy.add(Objects.requireNonNull(term, "key term"));
                }
                this.keyTerms = copy;
            }
            return this;
        }

        /**
         * Words or short phrases to look for; same as {@link #keyTerms(List)}.
         *
         * @param keyTerms the terms
         * @return this builder
         */
        public Builder keyTerms(String... keyTerms) {
            return keyTerms(keyTerms == null ? null : List.of(keyTerms));
        }

        /**
         * @param pauseThresholdMs the shortest silence counted as a pause, 200 to 5000 ms (server default 700)
         * @return this builder
         */
        public Builder pauseThresholdMs(int pauseThresholdMs) {
            this.pauseThresholdMs = pauseThresholdMs;
            return this;
        }

        /**
         * @param countLikeAsFiller whether "like" counts as a filler (server default false)
         * @return this builder
         */
        public Builder countLikeAsFiller(boolean countLikeAsFiller) {
            this.countLikeAsFiller = countLikeAsFiller;
            return this;
        }

        /**
         * Validates the arguments, reads the audio and builds the request.
         *
         * @return the request
         * @throws IllegalArgumentException if no audio was given or a value is out of range
         */
        public ExplainRequest build() {
            return new ExplainRequest(this);
        }
    }
}
