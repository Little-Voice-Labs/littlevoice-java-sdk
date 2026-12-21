package com.littlevoicelabs;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** Audio bytes buffered once (so retries can resend them) plus the upload filename. */
final class Audio {
    final byte[] bytes;
    final String filename;

    private Audio(byte[] bytes, String filename) {
        this.bytes = bytes;
        this.filename = filename;
    }

    static Audio of(Path path, byte[] bytes, InputStream stream, String filename) {
        int given = (path != null ? 1 : 0) + (bytes != null ? 1 : 0) + (stream != null ? 1 : 0);
        if (given == 0) {
            throw new IllegalArgumentException("audio is required");
        }
        if (given > 1) {
            throw new IllegalArgumentException("give audio once: a Path, byte[] or InputStream");
        }
        try {
            if (path != null) {
                Path name = path.getFileName();
                return new Audio(Files.readAllBytes(path), uploadName(filename, name != null ? name.toString() : null));
            }
            if (bytes != null) {
                return new Audio(bytes.clone(), uploadName(filename, null));
            }
            return new Audio(stream.readAllBytes(), uploadName(filename, null));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read audio: " + e.getMessage(), e);
        }
    }

    /**
     * The name sent with the upload: the caller's filename, else the file's own name, else
     * "audio". Only the last part of a path is sent, so no directory names leave the machine.
     */
    static String uploadName(String filename, String own) {
        String chosen = filename != null && !filename.isBlank() ? filename : own;
        if (chosen == null) {
            return "audio";
        }
        String[] parts = chosen.split("[\\\\/]", -1);
        String last = parts.length == 0 ? "" : parts[parts.length - 1].trim();
        return last.isEmpty() ? "audio" : last;
    }

    /** Shared audio setters for the request builders. */
    abstract static class Builder<B extends Builder<B>> {
        Path path;
        byte[] bytes;
        InputStream stream;
        String filename;

        @SuppressWarnings("unchecked")
        private B self() {
            return (B) this;
        }

        /**
         * Audio from a file (WAV, FLAC, MP3, M4A, OGG or WebM). The upload filename is the file's name.
         *
         * @param path the audio file
         * @return this builder
         */
        public B audio(Path path) {
            this.path = Objects.requireNonNull(path, "path");
            return self();
        }

        /**
         * Audio bytes. The upload filename is "audio" unless {@link #filename(String)} is set.
         *
         * @param bytes the audio bytes
         * @return this builder
         */
        public B audio(byte[] bytes) {
            this.bytes = Objects.requireNonNull(bytes, "bytes");
            return self();
        }

        /**
         * Audio bytes with an upload filename.
         *
         * @param bytes    the audio bytes
         * @param filename the upload filename
         * @return this builder
         */
        public B audio(byte[] bytes, String filename) {
            return audio(bytes).filename(filename);
        }

        /**
         * Audio from a stream, read fully when the request is built. The caller closes the stream.
         *
         * @param stream the audio stream
         * @return this builder
         */
        public B audio(InputStream stream) {
            this.stream = Objects.requireNonNull(stream, "stream");
            return self();
        }

        /**
         * Audio from a stream with an upload filename.
         *
         * @param stream   the audio stream
         * @param filename the upload filename
         * @return this builder
         */
        public B audio(InputStream stream, String filename) {
            return audio(stream).filename(filename);
        }

        /**
         * The upload filename (the server sniffs the format, so this is informational).
         *
         * @param filename the upload filename
         * @return this builder
         */
        public B filename(String filename) {
            this.filename = filename;
            return self();
        }

        Audio buildAudio() {
            return Audio.of(path, bytes, stream, filename);
        }
    }
}
