package com.wynnic;

import java.time.Instant;
import java.time.InstantSource;
import java.util.concurrent.CompletableFuture;
import java.util.function.LongFunction;

/**
 * Everything the library can ask, grouped by subject. Make one and use it everywhere.
 *
 * <p>No call holds up your thread. It gives a {@link CompletableFuture} that fails with an {@link ApiException} or a
 * {@link NoAnswerException}, and for players, their pictures and members also with a {@link BusyException}.
 * What needs a key fails with an {@link IllegalStateException} when there is none, and sends nothing. What you add to it usually runs on another thread, so go back to your own before you touch the game.
 * If you cancel it, the request can still go on.
 *
 * <p>Answers are kept as long as the API says, except pictures of players, which aren't kept. Everybody who asks gets the same objects. Don't change a list that you get.
 *
 * <p>Only a loop from {@link Territories#follow} has to be closed, and nothing here keeps your program running.
 */
public final class Client {
    private final Territories territories;
    private final Guilds guilds;
    private final Players players;
    private final Worlds worlds;
    private final WorldEvents worldEvents;
    private final Annihilation annihilation;
    private final Weights weights;
    private final GuildColors guildColors;
    private final SharedItems sharedItems;
    private final ItemPictures itemPictures;
    private final PlayerPictures playerPictures;
    private final Adverts adverts;
    private final Months months;
    private final DataFiles files;

    public Client() {
        this(new Settings());
    }

    public Client(Settings settings) {
        this(settings, Instant::now);
    }

    Client(Settings settings, InstantSource clock) {
        this(settings, clock, Asker::pause);
    }

    /** `pauses` gives a future for so many milliseconds, for a loop that follows captures. */
    Client(Settings settings, InstantSource clock, LongFunction<CompletableFuture<Void>> pauses) {
        var asker = Asker.ofApi(settings, clock);
        var data = Asker.ofData(settings, clock);
        territories = new Territories(asker, pauses);
        guilds = new Guilds(asker);
        players = new Players(asker);
        worlds = new Worlds(asker);
        worldEvents = new WorldEvents(asker);
        annihilation = new Annihilation(asker);
        weights = new Weights(asker);
        guildColors = new GuildColors(asker);
        sharedItems = new SharedItems(asker);
        itemPictures = new ItemPictures(asker);
        playerPictures = new PlayerPictures(asker);
        adverts = new Adverts(asker);
        months = new Months(asker, data);
        files = new DataFiles(data, new Folder(settings.folder), clock);
    }

    public Territories territories() {
        return territories;
    }

    public Guilds guilds() {
        return guilds;
    }

    public Players players() {
        return players;
    }

    public Worlds worlds() {
        return worlds;
    }

    public WorldEvents worldEvents() {
        return worldEvents;
    }

    public Annihilation annihilation() {
        return annihilation;
    }

    public Weights weights() {
        return weights;
    }

    public GuildColors guildColors() {
        return guildColors;
    }

    public SharedItems sharedItems() {
        return sharedItems;
    }

    public ItemPictures itemPictures() {
        return itemPictures;
    }

    public PlayerPictures playerPictures() {
        return playerPictures;
    }

    public Adverts adverts() {
        return adverts;
    }

    public Months months() {
        return months;
    }

    public DataFiles files() {
        return files;
    }
}
