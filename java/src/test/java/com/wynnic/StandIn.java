package com.wynnic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Listens at three addresses and answers the first request with the first answer, and so on. */
final class StandIn implements AutoCloseable {
    record Answer(Integer status, Map<String, String> headers, JsonObject body, String text, String base64, Double delay, Boolean drop) {}

    record Request(String to, String path, Map<String, String> query, Map<String, String> headers, Double after, Answer answer, List<Double> pause) {
        Request(String to, String path, Map<String, String> query, Map<String, String> headers, Double after, Answer answer) {
            this(to, path, query, headers, after, answer, null);
        }
    }

    record Came(String to, String path, Map<String, String> query, Map<String, String> headers, double secondsAfter) {}

    /** What Java sends when the library gives no name. */
    private static final String NAMELESS = "Java-http-client/";
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    final List<Came> came = new ArrayList<>();
    final String api;
    final String data;
    final String elsewhere;
    private final ExecutorService threads = Executors.newCachedThreadPool();
    private final List<HttpServer> servers = new ArrayList<>();
    private List<Request> expected = List.of();
    private boolean likeTheCases;
    private long last = System.nanoTime();

    StandIn() throws IOException {
        api = listen("api");
        data = listen("data");
        elsewhere = listen("elsewhere");
    }

    void expect(List<Request> requests) {
        expected = requests;
    }

    /** Gives the same answer to every request. */
    void always(Answer answer) {
        expected = Collections.nCopies(1000, new Request(null, "", null, null, null, answer));
    }

    /** Answers whatever the shared cases have an answer for. */
    void answerFrom(List<Request> cases) {
        expected = cases;
        likeTheCases = true;
    }

    static Answer answer(int status, Map<String, String> headers, String text) {
        return new Answer(status, headers, null, text, null, null, null);
    }

    private String listen(String to) throws IOException {
        var server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.setExecutor(threads);
        server.createContext("/", (exchange) -> {
            try (exchange) {
                give(exchange, next(to, exchange));
            } catch (InterruptedException closed) {
                Thread.currentThread().interrupt();
            }
        });
        server.start();
        servers.add(server);
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private synchronized Answer next(String to, HttpExchange exchange) {
        var address = exchange.getRequestURI();
        var query = queryIn(address.getRawQuery());
        var next = likeTheCases
                ? expected.stream().filter((one) -> address.getRawPath().equals(one.path) && query.equals(one.query == null ? Map.of() : one.query)).findFirst().orElse(null)
                : came.size() < expected.size() ? expected.get(came.size()) : null;
        var headers = new TreeMap<String, String>();
        if (next != null && next.headers != null) {
            for (var name : next.headers.keySet()) {
                var value = exchange.getRequestHeaders().getFirst(name);
                headers.put(name, name.equalsIgnoreCase("User-Agent") && value != null && value.startsWith(NAMELESS) ? null : value);
            }
        }
        var now = System.nanoTime();
        came.add(new Came(to, address.getRawPath(), query, headers, (now - last) / 1e9));
        last = now;
        return next == null ? answer(500, null, "The case has no answer for this request.") : next.answer;
    }

    private static Map<String, String> queryIn(String raw) {
        var query = new TreeMap<String, String>();
        if (raw == null) return query;
        for (var part : raw.split("&")) {
            var pair = part.split("=", 2);
            query.put(URLDecoder.decode(pair[0], StandardCharsets.UTF_8), URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
        }
        return query;
    }

    private static void give(HttpExchange exchange, Answer answer) throws IOException, InterruptedException {
        if (answer.delay != null) Thread.sleep((long) (answer.delay * 1000));
        if (Boolean.TRUE.equals(answer.drop)) return;
        if (answer.body != null) exchange.getResponseHeaders().set("Content-Type", "application/json");
        if (answer.headers != null) answer.headers.forEach(exchange.getResponseHeaders()::set);
        var bytes = answer.base64 != null
                ? Base64.getDecoder().decode(answer.base64)
                : (answer.text != null ? answer.text : GSON.toJson(answer.body)).getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(answer.status == null ? 200 : answer.status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) exchange.getResponseBody().write(bytes);
    }

    @Override
    public void close() {
        servers.forEach((server) -> server.stop(0));
        threads.shutdownNow();
    }
}
