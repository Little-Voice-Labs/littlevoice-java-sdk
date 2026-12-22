package com.littlevoicelabs;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

/**
 * Audio bytes buffered once (so retries can resend them) plus the upload filename. Audio from a
 * URL is held as the URL until the client downloads it, just before the API request.
 */
final class Audio {
    final byte[] bytes;
    final String filename;
    /** Set when the audio still has to be downloaded; {@link #bytes} is then null. */
    final URI url;

    private Audio(byte[] bytes, String filename, URI url) {
        this.bytes = bytes;
        this.filename = filename;
        this.url = url;
    }

    static Audio of(Path path, byte[] bytes, InputStream stream, String filename) {
        return of(path, bytes, stream, null, filename);
    }

    static Audio of(Path path, byte[] bytes, InputStream stream, URI url, String filename) {
        int given = (path != null ? 1 : 0) + (bytes != null ? 1 : 0) + (stream != null ? 1 : 0) + (url != null ? 1 : 0);
        if (given == 0) {
            throw new IllegalArgumentException("audio is required");
        }
        if (given > 1) {
            throw new IllegalArgumentException("give audio once: a path, URL, byte[] or InputStream");
        }
        try {
            if (path != null) {
                Path name = path.getFileName();
                return new Audio(Files.readAllBytes(path), uploadName(filename, name != null ? name.toString() : null), null);
            }
            if (url != null) {
                // The filename is worked out after the download, from this URL.
                return new Audio(null, filename, url);
            }
            if (bytes != null) {
                return new Audio(bytes.clone(), uploadName(filename, null), null);
            }
            return new Audio(stream.readAllBytes(), uploadName(filename, null), null);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read audio: " + e.getMessage(), e);
        }
    }

    /** Downloaded audio: the caller's filename, else the URL's last path segment, else "audio". */
    static Audio downloaded(byte[] bytes, String filename, URI url) {
        return new Audio(bytes, uploadName(filename, url.getPath()), null);
    }

    /** True for a string that names an http(s) URL rather than a file path (case-insensitive). */
    static boolean isUrl(String audio) {
        String lower = audio.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    /** An http(s) URI for a string the caller gave as a URL. */
    static URI toUrl(String audio) {
        try {
            return checkUrl(URI.create(audio.trim()));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("not a valid audio URL: " + e.getMessage(), e);
        }
    }

    static URI checkUrl(URI url) {
        String scheme = url.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                || url.getHost() == null) {
            throw new IllegalArgumentException("audio URLs must be http:// or https:// with a host");
        }
        return url;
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
        URI url;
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
         * Audio from a file path, or from a URL when the string starts with {@code http://} or
         * {@code https://} (see {@link #audio(URI)}).
         *
         * @param pathOrUrl a file path or an http(s) URL
         * @return this builder
         * @throws IllegalArgumentException if the string is blank or an invalid URL
         */
        public B audio(String pathOrUrl) {
            Objects.requireNonNull(pathOrUrl, "pathOrUrl");
            if (pathOrUrl.isBlank()) {
                throw new IllegalArgumentException("audio path or URL must not be empty");
            }
            if (isUrl(pathOrUrl)) {
                this.url = toUrl(pathOrUrl);
                return self();
            }
            return audio(Path.of(pathOrUrl));
        }

        /**
         * Audio from an http(s) URL. The client downloads it once, just before the API request,
         * with its own timeout and no retries, following redirects. Your API key and other Little
         * Voice headers are never sent to the URL's host. Responses over 50 MB are refused. The
         * upload filename is the URL's last path segment, else "audio".
         *
         * @param url an http or https URL
         * @return this builder
         * @throws IllegalArgumentException if the URL is not http(s) or has no host
         */
        public B audio(URI url) {
            this.url = checkUrl(Objects.requireNonNull(url, "url"));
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
            return Audio.of(path, bytes, stream, url, filename);
        }
    }
}
