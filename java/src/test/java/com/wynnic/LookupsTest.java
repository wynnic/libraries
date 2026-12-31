package com.wynnic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.ConnectException;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.SocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What the shared cases don't show of players and members of guilds. */
class LookupsTest {
    private static final String KEY = "platform_public_only-for-these-cases";
    private static final String GUILD = "0dd24dcc-370c-4e27-a1b4-2dfa92e76667";
    private static final String PLAYER = "7d2f4c1e-0b6a-4f0e-9c55-1a2b3c4d5e6f";
    private static final StandIn.Answer PICTURE = new StandIn.Answer(200, Map.of("Cache-Control", "private, max-age=120"), null, null,
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGP438AAAAQBAYDFKhhdAAAAAElFTkSuQmCC", null, null);

    @TempDir
    Path folder;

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
    void theClassOfACharacterHasAnotherNameInJava() {
        server.always(StandIn.answer(200, null, "{\"data\":[{\"class\":\"archer\",\"professions\":{\"fishing\":{\"level\":73}}}]}"));
        var archer = clientHere().players().characters(PLAYER).join().data().get(0);
        assertEquals("archer", archer.playerClass());
        assertEquals(73, archer.professions().get("fishing").level());
    }

    @Test
    void nothingAboutAPlayerIsWrittenToDisk() throws IOException {
        server.always(StandIn.answer(200, Map.of("Cache-Control", "private, max-age=120"), "{\"data\":[]}"));
        var api = new Client(new Settings().apiAddress(server.api).key(KEY).folder(folder));
        api.guilds().members(GUILD).join();
        api.players().find("ExamplePlayer").join();
        api.adverts().nowWithPlayers().toList().join();
        try (var files = Files.list(folder)) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void aPictureOfAPlayerIsNotWrittenToDiskEither() throws IOException {
        server.always(PICTURE);
        new Client(new Settings().apiAddress(server.api).key(KEY).folder(folder)).playerPictures().get(PLAYER).join();
        try (var files = Files.list(folder)) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void aPictureOfAPlayerIsNotKeptAndPushesOutNothing() {
        var guild = StandIn.answer(200, Map.of("Cache-Control", "max-age=300"), "{\"data\":{}}");
        server.expect(IntStream.rangeClosed(1, 101).mapToObj((number) -> new StandIn.Request(null, "", null, null, null, number <= 100 ? guild : PICTURE)).toList());
        var api = clientHere();
        for (var number = 1; number <= 100; number++) api.guilds().get("" + number).join();
        api.playerPictures().get(PLAYER).join();
        api.guilds().get("1").join();
        assertEquals(101, server.came.size());
    }

    @Test
    void aMissingApiIsBusyAndNothingElseIsAsked() {
        server.close();
        var asked = ConcurrentHashMap.<String>newKeySet();
        var own = HttpClient.newBuilder().proxy(new ProxySelector() {
            @Override
            public List<Proxy> select(URI address) {
                asked.add(address.getHost());
                return List.of(Proxy.NO_PROXY);
            }

            @Override
            public void connectFailed(URI address, SocketAddress proxy, IOException error) {}
        }).build();
        var error = assertThrows(CompletionException.class, () -> new Client(new Settings().apiAddress(server.api).key(KEY).httpClient(own)).players().get(PLAYER).join());
        var busy = assertInstanceOf(BusyException.class, error.getCause());
        assertNull(busy.seconds());
        assertEquals(URI.create("https://api.wynncraft.com/v3/player/" + PLAYER), busy.address());
        assertInstanceOf(ConnectException.class, assertInstanceOf(NoAnswerException.class, busy.getCause()).getCause());
        assertEquals(Set.of("127.0.0.1"), asked);
    }

    @Test
    void busyIsFoundInWhateverJavaPutsAroundIt() {
        server.always(StandIn.answer(503, Map.of("Retry-After", "20"), ""));
        var api = clientHere();
        var first = new CompletableFuture<Throwable>();
        var later = new CompletableFuture<Throwable>();
        api.guilds().members(GUILD).whenComplete((members, error) -> first.complete(error));
        api.guilds().members(GUILD).thenApply(Live.GuildMemberList::data).whenComplete((members, error) -> later.complete(error));
        assertSame(first.join(), BusyException.in(first.join()));
        assertInstanceOf(CompletionException.class, later.join());
        assertEquals(20, BusyException.in(later.join()).seconds());
        assertEquals(20, BusyException.in(assertThrows(ExecutionException.class, () -> api.guilds().members(GUILD).get())).seconds());
        assertNull(BusyException.in(null));
        assertNull(BusyException.in(new CompletionException(new IllegalStateException())));
    }

    @Test
    void whomYouLookedUpIsOnlyInTheAddress() {
        server.always(StandIn.answer(503, Map.of("Retry-After", "20"), ""));
        var busy = BusyException.in(assertThrows(CompletionException.class, () -> clientHere().players().find("ExamplePlayer").join()));
        assertTrue(busy.address().toString().contains("exampleplayer"));
        for (Throwable one = busy; one != null; one = one.getCause()) assertFalse(one.toString().toLowerCase().contains("exampleplayer"), one::toString);
    }

    @Test
    void theAddressesAreThoseInTheDescriptionOfTheApi() throws IOException {
        server.always(StandIn.answer(503, null, ""));
        var api = clientHere();
        // Our API asks for UUIDs in small letters too, and Wynncraft writes them so.
        assertDescribed("/guilds/v1/{uuid}/members", "{uuid}", GUILD, api.guilds().members(GUILD.toUpperCase()));
        assertDescribed("/players/v1", "{name}", "exampleplayer", api.players().find("ExamplePlayer"));
        assertDescribed("/players/v1/{uuid}", "{uuid}", PLAYER, api.players().get(PLAYER.toUpperCase()));
        assertDescribed("/players/v1/{uuid}/characters", "{uuid}", PLAYER, api.players().characters(PLAYER.toUpperCase()));
        assertDescribed("/player-pictures/v1/{uuid}", "{uuid}", PLAYER, api.playerPictures().get(PLAYER.toUpperCase()));
    }

    private static void assertDescribed(String path, String gap, String value, CompletableFuture<?> lookup) throws IOException {
        var busy = BusyException.in(assertThrows(CompletionException.class, lookup::join));
        var description = JsonParser.parseString(Files.readString(Path.of("../descriptions/api.json"))).getAsJsonObject()
                .getAsJsonObject("paths").getAsJsonObject(path).getAsJsonObject("get").get("description").getAsString();
        assertTrue(description.contains("`" + busy.address().toString().replace(value, gap) + "`"), path + ": " + busy.address());
    }

    private Client clientHere() {
        return new Client(new Settings().apiAddress(server.api).key(KEY));
    }
}
