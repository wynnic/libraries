package placeholder;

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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Players, and members of guilds. */
class LookupsTest {
    private static final String KEY = "platform_public_only-for-these-cases";
    private static final String GUILD = "0dd24dcc-370c-4e27-a1b4-2dfa92e76667";
    private static final String PLAYER = "7d2f4c1e-0b6a-4f0e-9c55-1a2b3c4d5e6f";
    private static final Map<String, String> PRIVATE = Map.of("Cache-Control", "private, max-age=120");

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
    void theMembersOfAGuildComeWithTheGuildAndHowManyAreLeftOut() {
        answer("""
            {"readAt":"2026-12-27T18:03:11.000Z","guild":{"uuid":"%s","name":"Aequitas","prefix":"Aeq","level":128,"xpPercent":41.5,"territories":12,"wars":187339,"raids":99933,"createdAt":"2019-11-24T19:20:05.860Z"},"leftOut":1,
             "data":[{"player":{"uuid":"%s","name":"ExamplePlayer"},"rank":"chief","xpGiven":48201993311,"online":true,"world":"EU3","totals":{"hoursPlayed":812.4,"raidsWithThisGuild":{"total":37,"grootslang":10}},"hides":[]},
                     {"player":{"uuid":"3b9a6f02-5c1d-4e8a-b7f4-6d5c4b3a2f1e","name":"PebbleOtter"},"rank":"recruit","xpGiven":null,"online":null,"totals":null,"hides":["totals","lastSeen"]}]}""".formatted(GUILD, PLAYER));
        var members = clientHere().guilds().members(GUILD).join();
        assertEquals("/guilds/v1/" + GUILD + "/members", server.came.get(0).path());
        assertEquals("2026-12-27T18:03:11.000Z", members.readAt());
        assertEquals("Aequitas", members.guild().name());
        assertEquals(1, members.leftOut());
        assertEquals("ExamplePlayer", members.data().get(0).player().name());
        assertEquals(10, members.data().get(0).totals().raidsWithThisGuild().grootslang());
        assertNull(members.data().get(1).totals());
        assertEquals(List.of("totals", "lastSeen"), members.data().get(1).hides());
    }

    @Test
    void aNameCanFitSeveralPlayers() {
        answer("""
            {"readAt":"2026-12-27T18:03:11.000Z","data":[{"uuid":"%s","name":"ExamplePlayer"},{"uuid":"3b9a6f02-5c1d-4e8a-b7f4-6d5c4b3a2f1e","name":"ExamplePlayer"}]}""".formatted(PLAYER));
        List<Live.Player> players = clientHere().players().find("ExamplePlayer").join();
        assertEquals("/players/v1", server.came.get(0).path());
        assertEquals(Map.of("name", "ExamplePlayer"), server.came.get(0).query());
        assertEquals(2, players.size());
        assertEquals(PLAYER, players.get(0).uuid());
    }

    @Test
    void onePlayerComesWithWhenItWasRead() {
        answer("""
            {"readAt":"2026-12-27T18:03:11.000Z","data":{"uuid":"%s","name":"ExamplePlayer","supportRank":"hero","guild":{"uuid":"%s","name":"Aequitas","prefix":"Aeq","rank":"chief"},"totals":{"wars":214},"hides":["huntedCharacters"]}}""".formatted(PLAYER, GUILD));
        var player = clientHere().players().get(PLAYER).join();
        assertEquals("/players/v1/" + PLAYER, server.came.get(0).path());
        assertEquals("2026-12-27T18:03:11.000Z", player.readAt());
        assertEquals("chief", player.data().guild().rank());
        assertEquals(214, player.data().totals().wars());
        assertEquals(List.of("huntedCharacters"), player.data().hides());
    }

    @Test
    void charactersComeWithWhatThePlayerHides() {
        answer("""
            {"readAt":"2026-12-27T18:03:11.000Z","player":{"uuid":"%s","name":"ExamplePlayer"},"hides":["huntedCharacters"],"data":[{"uuid":"c4a7e1b8-2d3f-4a5b-8c6d-9e0f1a2b3c4d","class":"archer","level":106,"professions":{"fishing":{"level":73,"xpPercent":41}},"dungeons":{"total":2,"byName":{"Decrepit Sewers":2}},"hides":[]}]}""".formatted(PLAYER));
        var characters = clientHere().players().characters(PLAYER).join();
        assertEquals("/players/v1/" + PLAYER + "/characters", server.came.get(0).path());
        assertEquals("ExamplePlayer", characters.player().name());
        assertEquals(List.of("huntedCharacters"), characters.hides());
        assertEquals("archer", characters.data().get(0).playerClass());
        assertEquals(73, characters.data().get(0).professions().get("fishing").level());
        assertEquals(2, characters.data().get(0).dungeons().byName().get("Decrepit Sewers"));
    }

    @Test
    void hiddenCharactersAreNullAndNotAnEmptyList() {
        answer("{\"player\":{\"name\":\"ExamplePlayer\"},\"hides\":[\"characters\"],\"data\":null}");
        assertNull(clientHere().players().characters(PLAYER).join().data());
    }

    @Test
    void advertsWithPlayersComeInPages() {
        server.expect(List.of(
                new StandIn.Request(null, "", null, null, null, StandIn.answer(200, PRIVATE, "{\"data\":[{\"id\":\"1\",\"price\":4096,\"player\":{\"uuid\":\"" + PLAYER + "\",\"name\":\"ExamplePlayer\"}}],\"next\":\"1\"}")),
                new StandIn.Request(null, "", null, null, null, StandIn.answer(200, PRIVATE, "{\"data\":[{\"id\":\"2\"}],\"next\":null}"))));
        var adverts = clientHere().adverts().withPlayers().toList().join();
        assertEquals(2, adverts.size());
        assertEquals("ExamplePlayer", adverts.get(0).player().name());
        assertEquals("/adverts/v1/with-players", server.came.get(1).path());
        assertEquals(Map.of("limit", "1000", "after", "1"), server.came.get(1).query());
    }

    @Test
    void nothingAboutAPlayerIsWrittenToDisk() throws IOException {
        answer("{\"data\":[]}");
        var api = new Client(new Settings().apiAddress(server.api).key(KEY).folder(folder));
        api.guilds().members(GUILD).join();
        api.players().find("ExamplePlayer").join();
        api.adverts().withPlayers().toList().join();
        try (var files = Files.list(folder)) {
            assertEquals(0, files.count());
        }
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
        var error = assertThrows(CompletionException.class, () -> new Client(new Settings().apiAddress(server.api).httpClient(own)).players().get(PLAYER).join());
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
    }

    private static void assertDescribed(String path, String gap, String value, CompletableFuture<?> lookup) throws IOException {
        var busy = BusyException.in(assertThrows(CompletionException.class, lookup::join));
        var description = JsonParser.parseString(Files.readString(Path.of("../descriptions/api.json"))).getAsJsonObject()
                .getAsJsonObject("paths").getAsJsonObject(path).getAsJsonObject("get").get("description").getAsString();
        assertTrue(description.contains("`" + busy.address().toString().replace(value, gap) + "`"), path + ": " + busy.address());
    }

    @Test
    void aPrintedClientDoesNotShowTheKey() {
        var settings = new Settings().key(KEY);
        assertFalse((settings + " " + new Client(settings)).contains(KEY));
    }

    private void answer(String body) {
        server.always(StandIn.answer(200, PRIVATE, body));
    }

    private Client clientHere() {
        return new Client(new Settings().apiAddress(server.api).key(KEY));
    }
}
