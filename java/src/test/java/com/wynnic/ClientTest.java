package com.wynnic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.ServerSocket;
import java.net.SocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** What only Java has, or what can't be seen in a shared case. */
class ClientTest {
    private static final Map<String, String> KEPT = Map.of("Cache-Control", "max-age=300");

    private StandIn server;

    @BeforeEach
    void start() throws IOException {
        server = new StandIn();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    @Test
    void itNeverWaitsUnlessYouAllowIt() {
        server.always(StandIn.answer(429, Map.of("Retry-After", "1"), ""));
        var error = assertThrows(CompletionException.class, () -> clientHere().guilds().get("one").join());
        assertEquals(1, assertInstanceOf(LimitException.class, error.getCause()).seconds());
        assertEquals(1, server.came.size());
    }

    @Test
    void largeWholeNumbersArriveExactly() {
        server.always(StandIn.answer(200, KEPT, "{\"data\":[{\"xp\":9007199254740993}]}"));
        assertEquals(9007199254740993L, clientHere().guilds().onDay("2026-12-26").join().data().get(0).xp());
    }

    @Test
    void itAsksForCompressedAnswersAndUnpacksThem() throws IOException {
        var packed = new ByteArrayOutputStream();
        try (var gzip = new GZIPOutputStream(packed)) {
            gzip.write("{\"data\":{\"name\":\"Aequitas\"}}".getBytes(StandardCharsets.UTF_8));
        }
        var answer = new StandIn.Answer(200, Map.of("Content-Encoding", "gzip"), null, null, Base64.getEncoder().encodeToString(packed.toByteArray()), null, null);
        server.expect(List.of(new StandIn.Request(null, "", null, Map.of("Accept-Encoding", "gzip"), null, answer)));
        assertEquals("Aequitas", clientHere().guilds().get("one").join().name());
        assertEquals("gzip", server.came.get(0).headers().get("Accept-Encoding"));
    }

    @Test
    void aHundredAnswersAreKeptAndOneMorePushesOutTheOldest() {
        server.always(StandIn.answer(200, KEPT, "{\"data\":{}}"));
        var api = clientHere();
        for (var guild = 1; guild <= 101; guild++) api.guilds().get("" + guild).join();
        api.guilds().get("2").join();
        assertEquals(101, server.came.size());
        api.guilds().get("1").join();
        assertEquals(102, server.came.size());
    }

    @Test
    void cancellingOneCallDoesNotStopAnEqualOne() {
        var answer = new StandIn.Answer(200, KEPT, null, "{\"data\":{\"name\":\"Aequitas\"}}", null, 0.2, null);
        server.always(answer);
        var api = clientHere();
        var cancelled = api.guilds().get("one");
        var other = api.guilds().get("one");
        cancelled.cancel(true);
        assertEquals("Aequitas", other.join().name());
        assertEquals(1, server.came.size());
    }

    @Test
    void theFirstErrorHandlerGetsTheErrorItself() {
        server.always(StandIn.answer(404, null, ""));
        var error = new CompletableFuture<Throwable>();
        clientHere().guilds().get("one").whenComplete((guild, failure) -> error.complete(failure));
        assertInstanceOf(ApiException.class, error.join());
    }

    @Test
    void anHttpClientOfYourOwnSendsEveryRequestAwayFromYourThreadAndStaysOpen() throws Exception {
        server.always(StandIn.answer(200, KEPT, "{\"data\":{\"name\":\"Aequitas\"}}"));
        var sender = new CompletableFuture<Thread>();
        var own = HttpClient.newBuilder().proxy(new ProxySelector() {
            @Override
            public List<Proxy> select(URI address) {
                sender.complete(Thread.currentThread());
                return List.of(new Proxy(Proxy.Type.HTTP, hostOf(server.api)));
            }

            @Override
            public void connectFailed(URI address, SocketAddress proxy, IOException error) {}
        }).build();

        var api = new Client(new Settings().apiAddress("http://api.example").httpClient(own));
        assertEquals("Aequitas", api.guilds().get("one").join().name());
        assertNotEquals(Thread.currentThread(), sender.join());
        assertEquals("/guilds/v1/one", server.came.get(0).path());

        var request = HttpRequest.newBuilder(URI.create("http://api.example/still-open")).build();
        assertEquals(200, own.send(request, BodyHandlers.discarding()).statusCode());
    }

    @Test
    void aClientThatWouldTakeTheKeyAlongIsRefused() {
        var follows = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
        assertThrows(IllegalArgumentException.class, () -> new Client(new Settings().key("platform_secret_only-for-these-cases").httpClient(follows)));
    }

    @Test
    void afterALostConnectionOnlyJavaItselfTriesAgain() {
        server.always(new StandIn.Answer(null, null, null, null, null, null, true));
        var key = "platform_secret_only-for-these-cases";
        var api = new Client(new Settings().apiAddress(server.api).key(key));
        var error = assertThrows(CompletionException.class, () -> api.guilds().get("one").join());
        CasesTest.assertSafe(assertInstanceOf(NoAnswerException.class, error.getCause()), key);
        assertTrue(server.came.size() <= 5, server.came.size() + " requests");
    }

    @Test
    void anErrorNamesOnlyTheHost() {
        server.always(StandIn.answer(200, null, "<!doctype html>"));
        var error = assertThrows(CompletionException.class, () -> clientHere().guilds().get("only-for-this-test").join());
        var printed = new StringWriter();
        error.printStackTrace(new PrintWriter(printed));
        assertTrue(printed.toString().contains("from 127.0.0.1"), printed::toString);
        assertFalse(printed.toString().contains("only-for-this-test"), printed::toString);
    }

    @Test
    void keptPagesAreNotReadOnTheThreadOfTheCaller() {
        server.always(StandIn.answer(200, KEPT, "{\"data\":[{\"id\":\"1\"}],\"next\":null}"));
        var changes = clientHere().territories().changes();
        changes.toList().join();
        var reader = new AtomicReference<Thread>();
        changes.forEach((change) -> reader.set(Thread.currentThread())).join();
        assertNotEquals(Thread.currentThread(), reader.get());
        assertEquals(1, server.came.size());
    }

    @Test
    void noFurtherPageIsAskedForAfterYouCancelOrThrow() throws Exception {
        server.always(StandIn.answer(200, null, "{\"data\":[{\"id\":\"1\"}],\"next\":\"1\"}"));
        var reading = new CompletableFuture<CompletableFuture<Void>>();
        var cancelled = new CompletableFuture<Void>();
        reading.complete(clientHere().territories().changes().forEach((change) -> {
            reading.join().cancel(true);
            cancelled.complete(null);
        }));
        cancelled.join();
        Thread.sleep(200);
        assertEquals(1, server.came.size());

        var mine = new IllegalStateException("mine");
        var error = new CompletableFuture<Throwable>();
        clientHere().territories().changes().forEach((change) -> { throw mine; }).whenComplete((nothing, failure) -> error.complete(failure));
        assertSame(mine, error.join());
        assertEquals(2, server.came.size());
    }

    @Test
    void closingALoopThatFollowsCapturesEndsItWhereverItIs() throws Exception {
        var page = StandIn.answer(200, null, "{\"data\":[{\"id\":\"1\"}],\"next\":\"1\"}");
        var empty = StandIn.answer(200, null, "{\"data\":[],\"next\":\"1\"}");
        var slow = new StandIn.Answer(200, null, null, "{}", null, 5.0, null);
        var atALimit = StandIn.answer(429, Map.of("Retry-After", "1"), "");
        for (var answers : List.of(List.of(empty), List.of(page, slow), List.of(page, atALimit))) {
            server.came.clear();
            server.expect(answers.stream().map((answer) -> new StandIn.Request(null, "", null, null, null, answer)).toList());
            var pauses = new ArrayList<CompletableFuture<Void>>();
            var api = new Client(new Settings().apiAddress(server.api).longestWait(Duration.ofSeconds(60)), Instant::now, (milliseconds) -> {
                pauses.add(Asker.pause(milliseconds));
                return pauses.get(0);
            });
            var heard = new ArrayList<Object>();
            var following = api.territories().follow("latest", heard::add, heard::add);
            Thread.sleep(300);
            following.close();
            following.close();
            Thread.sleep(1200);
            assertEquals(1, heard.size(), "After it is closed, there is no page and no error");
            assertEquals(answers.size(), server.came.size());
            assertTrue(pauses.stream().allMatch(CompletableFuture::isDone));
        }
    }

    @Test
    void closingALoopThatFollowsCapturesEndsItsRequest() throws Exception {
        try (var listening = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            var api = new Client(new Settings().apiAddress("http://127.0.0.1:" + listening.getLocalPort()));
            var following = api.territories().follow("latest", (page) -> {}, (error) -> {});
            try (var connection = listening.accept()) {
                connection.setSoTimeout(5000);
                connection.getInputStream().read();
                following.close();
                // There is only an end to what comes if the library closes the connection.
                connection.getInputStream().readAllBytes();
            }
        }
    }

    @Test
    void anErrorEndsALoopThatFollowsCapturesAndIsNeverLost() throws Exception {
        server.always(StandIn.answer(200, null, "{\"data\":[{\"id\":\"1\"}],\"next\":\"1\"}"));
        var mine = new IllegalStateException("mine");
        var error = new CompletableFuture<Throwable>();
        clientHere().territories().follow("latest", (page) -> { throw mine; }, error::complete);
        assertSame(mine, error.get(5, TimeUnit.SECONDS));
        Thread.sleep(100);
        assertEquals(1, server.came.size());
        assertThrows(NullPointerException.class, () -> clientHere().territories().follow(null, (page) -> {}, (failure) -> {}));
    }

    @Test
    void aCallRightAfterTheOnlyOneWasCancelledAsksAgain() {
        server.always(StandIn.answer(200, KEPT, "{\"data\":{\"name\":\"Aequitas\"}}"));
        var api = clientHere();
        for (var guild = 0; guild < 100; guild++) {
            api.guilds().get("" + guild).cancel(true);
            assertEquals("Aequitas", api.guilds().get("" + guild).join().name());
        }
    }

    @Test
    void anAdvertToDrawNeedsAnItem() {
        assertThrows(IllegalArgumentException.class, () -> clientHere().itemPictures().advert(new AdvertToDraw().type("sell").priceKind("open")));
    }

    @Test
    void aLimitBelowOneIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> clientHere().adverts().now().limit(0));
    }

    @Test
    void redirectsThatNeverEndAreAnError() {
        server.always(StandIn.answer(307, Map.of("Location", "/again"), ""));
        var error = assertThrows(CompletionException.class, () -> clientHere().guilds().get("one").join());
        assertEquals(307, assertInstanceOf(ApiException.class, error.getCause()).status());
    }

    @Test
    void aTimeOrNumberOfTriesOutOfRangeIsRefused() {
        for (var settings : List.of(
                new Settings().longestWait(Duration.ofSeconds(-1)),
                new Settings().longestWait(Duration.ofHours(2)),
                new Settings().timeout(Duration.ZERO),
                new Settings().timeout(Duration.ofHours(2)),
                new Settings().moreTries(-1),
                new Settings().moreTries(3))) {
            assertThrows(IllegalArgumentException.class, () -> new Client(settings));
        }
    }

    @Test
    void aProgramEndsWhileACallWaitsAndAnotherIsCancelled() throws Exception {
        server.expect(List.of(
                new StandIn.Request(null, "", null, null, null, StandIn.answer(429, Map.of("Retry-After", "60"), "")),
                new StandIn.Request(null, "", null, null, null, new StandIn.Answer(200, null, null, "{}", null, 60.0, null))));
        var java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var program = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"), UnfinishedCalls.class.getName(), server.api).inheritIO().start();
        try {
            assertTrue(program.waitFor(20, TimeUnit.SECONDS), "The program is still running");
            assertEquals(0, program.exitValue());
            assertEquals(2, server.came.size());
        } finally {
            program.destroyForcibly();
        }
    }

    private Client clientHere() {
        return new Client(new Settings().apiAddress(server.api));
    }

    private static InetSocketAddress hostOf(String address) {
        var uri = URI.create(address);
        return new InetSocketAddress(uri.getHost(), uri.getPort());
    }
}
