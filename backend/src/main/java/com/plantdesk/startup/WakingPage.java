package com.plantdesk.startup;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Answers on the web port while Spring is still starting.
 *
 * <p>The live demo sleeps when idle, and starting takes longer than the host's proxy will wait,
 * so the first visitor used to get a 502. With {@code WAKING_PAGE=true} they get a small page
 * within a few seconds, which opens the app as soon as {@code /actuator/health} is up.
 *
 * <p>It uses only the JDK, because nothing else is loaded yet when it has to answer.
 * {@link WakingPageHandover} closes it just before Tomcat takes the port.
 */
public final class WakingPage {

    private static HttpServer server;
    private static ExecutorService workers;

    private WakingPage() {}

    /** Starts the page if the environment asks for it. A failure here must never stop the app itself. */
    public static void startIfEnabled(Map<String, String> env) {
        if (!Boolean.parseBoolean(env.get("WAKING_PAGE"))) {
            return;
        }
        try {
            start(Integer.parseInt(env.getOrDefault("PORT", "8080")));
        } catch (IOException | RuntimeException e) {
            System.err.println("Waking page not started: " + e);
        }
    }

    /** @return the port it listens on, which matters when asked for port 0 */
    static synchronized int start(int port) throws IOException {
        byte[] page;
        try (InputStream in = WakingPage.class.getResourceAsStream("/startup/waking.html")) {
            page = in.readAllBytes();
        }
        workers = Executors.newFixedThreadPool(2);
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(workers);
        server.createContext("/", exchange -> {
            try (exchange) {
                boolean document = "GET".equals(exchange.getRequestMethod())
                        && !exchange.getRequestURI().getPath().startsWith("/actuator")
                        && !exchange.getRequestURI().getPath().startsWith("/api");
                exchange.getResponseHeaders().set("Retry-After", "5");
                exchange.getResponseHeaders().set("Cache-Control", "no-store");
                if (document) {
                    exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
                    exchange.sendResponseHeaders(503, page.length);
                    exchange.getResponseBody().write(page);
                } else {
                    exchange.sendResponseHeaders(503, -1);
                }
            }
        });
        server.start();
        return server.getAddress().getPort();
    }

    public static synchronized void stop() {
        if (server != null) {
            server.stop(0);
            workers.shutdown();
            server = null;
            workers = null;
        }
    }
}
