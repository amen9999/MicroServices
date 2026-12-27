package com.library.member;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** A small HTTP server that takes the place of book-service and can fail or be slow on demand. */
class FakeBookService {

    final AtomicInteger calls = new AtomicInteger();
    volatile int failuresLeft;
    volatile long delayMillis;

    private final HttpServer server;

    FakeBookService() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/books/", exchange -> {
            calls.incrementAndGet();
            sleep(delayMillis);
            String id = exchange.getRequestURI().getPath().substring("/books/".length());
            int status = 200;
            if (failuresLeft > 0) {
                failuresLeft--;
                status = 500;
            } else if (id.equals("999")) {
                status = 404;
            }
            byte[] body = (status == 200
                    ? "{\"id\": %s, \"title\": \"Book %s\", \"author\": \"Someone\"}".formatted(id, id)
                    : "{}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    void reset() {
        calls.set(0);
        failuresLeft = 0;
        delayMillis = 0;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
