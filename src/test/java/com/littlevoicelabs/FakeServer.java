package com.littlevoicelabs;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/** An in-process HTTP server that replays scripted responses and records requests. */
final class FakeServer implements AutoCloseable {
    record Recorded(String method, String path, String rawQuery, Map<String, List<String>> headers, byte[] body) {
        String header(String name) {
            for (Map.Entry<String, List<String>> e : headers.entrySet()) {
                if (e.getKey().equalsIgnoreCase(name)) {
                    return e.getValue().get(0);
                }
            }
            return null;
        }

        String bodyText() {
            return new String(body, StandardCharsets.UTF_8);
        }

        /** The value of a multipart text field, or null when absent. */
        String field(String name) {
            String text = bodyText();
            String marker = "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n";
            int i = text.indexOf(marker);
            if (i < 0) {
                return null;
            }
            int start = i + marker.length();
            return text.substring(start, text.indexOf("\r\n--", start));
        }

        /** Every value of a multipart text field, in order (empty when absent). */
        List<String> fields(String name) {
            String text = bodyText();
            String marker = "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n";
            List<String> values = new ArrayList<>();
            for (int i = text.indexOf(marker); i >= 0; i = text.indexOf(marker, i + 1)) {
                int start = i + marker.length();
                values.add(text.substring(start, text.indexOf("\r\n--", start)));
            }
            return values;
        }
    }

    record Reply(int status, Map<String, String> headers, String body, long delayMs) {}

    private final HttpServer server;
    private final Deque<Reply> replies = new ArrayDeque<>();
    final List<Recorded> requests = new ArrayList<>();

    FakeServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(Executors.newCachedThreadPool());
        server.createContext("/", exchange -> {
            byte[] body = exchange.getRequestBody().readAllBytes();
            Reply reply;
            synchronized (this) {
                requests.add(new Recorded(exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
                        exchange.getRequestURI().getRawQuery(), Map.copyOf(exchange.getRequestHeaders()), body));
                reply = replies.isEmpty() ? new Reply(500, Map.of(), "{\"error\":{\"code\":\"no_reply\",\"message\":\"none scripted\"}}", 0) : replies.poll();
            }
            if (reply.delayMs() > 0) {
                try {
                    Thread.sleep(reply.delayMs());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            byte[] out = reply.body().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            reply.headers().forEach((k, v) -> exchange.getResponseHeaders().set(k, v));
            try {
                exchange.sendResponseHeaders(reply.status(), out.length == 0 ? -1 : out.length);
                if (out.length > 0) {
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(out);
                    }
                }
            } catch (IOException ignored) {
                // client gave up (timeout test)
            } finally {
                exchange.close();
            }
        });
        server.start();
    }

    synchronized FakeServer reply(int status, String body) {
        replies.add(new Reply(status, Map.of(), body, 0));
        return this;
    }

    synchronized FakeServer reply(int status, String body, Map<String, String> headers) {
        replies.add(new Reply(status, headers, body, 0));
        return this;
    }

    synchronized FakeServer replyAfter(long delayMs, int status, String body) {
        replies.add(new Reply(status, Map.of(), body, delayMs));
        return this;
    }

    synchronized Recorded last() {
        return requests.get(requests.size() - 1);
    }

    synchronized int count() {
        return requests.size();
    }

    /** Serves this path (and below) with its own handler, outside the scripted replies. */
    FakeServer route(String path, com.sun.net.httpserver.HttpHandler handler) {
        server.createContext(path, handler);
        return this;
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
