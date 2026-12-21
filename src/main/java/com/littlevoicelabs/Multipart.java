package com.littlevoicelabs;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** A multipart/form-data body built by hand. */
final class Multipart {
    final String boundary = "littlevoice-" + UUID.randomUUID().toString().replace("-", "");
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    Multipart field(String name, Object value) {
        if (value == null) {
            return this;
        }
        write("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n");
        write(format(value));
        write("\r\n");
        return this;
    }

    /** One field per value, all with the same name (nothing when values is null). */
    Multipart fields(String name, Iterable<?> values) {
        if (values != null) {
            for (Object value : values) {
                field(name, value);
            }
        }
        return this;
    }

    Multipart file(String name, Audio audio) {
        write("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"; filename=\""
                + escape(audio.filename) + "\"\r\nContent-Type: application/octet-stream\r\n\r\n");
        out.writeBytes(audio.bytes);
        write("\r\n");
        return this;
    }

    byte[] finish() {
        write("--" + boundary + "--\r\n");
        return out.toByteArray();
    }

    String contentType() {
        return "multipart/form-data; boundary=" + boundary;
    }

    /** Numbers as plain decimals: 50.0 becomes "50", 0.5 stays "0.5", never an exponent. */
    static String format(Object value) {
        if (value instanceof Double || value instanceof Float) {
            return BigDecimal.valueOf(((Number) value).doubleValue()).stripTrailingZeros().toPlainString();
        }
        return value.toString();
    }

    private static String escape(String filename) {
        return filename.replace("\r", "").replace("\n", "").replace("\"", "%22");
    }

    private void write(String s) {
        out.writeBytes(s.getBytes(StandardCharsets.UTF_8));
    }
}
