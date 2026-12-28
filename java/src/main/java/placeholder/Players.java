package placeholder;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * What players have done. It needs a key, and an owner of your project has to accept the rules for data about players first.
 * What a player hides is null, and {@code hides} says so. When our API is full or can't be reached, a call fails with a {@link BusyException}.
 */
public final class Players {
    private final Asker asker;

    Players(Asker asker) {
        this.asker = asker;
    }

    /** Everyone who had this name when they last played. It has to be the whole name, but capitals don't matter. Always a list, because names get used again. Store the UUID. */
    public CompletableFuture<List<Live.Player>> find(String name) {
        return asker.lookUp("player/" + Asker.encodedSmall(name), "/players/v1", Live.PlayerList.class, Live.PlayerList::data, "name", name);
    }

    /** One player, with their guild and totals. */
    public CompletableFuture<Live.PlayerAnswer> get(String uuid) {
        return asker.lookUp("player/" + Asker.encodedSmall(uuid), "/players/v1/" + Asker.encoded(uuid), Live.PlayerAnswer.class, Function.identity());
    }

    /** A player's characters. {@code data} is null when we can't tell which there are, normally because the player hides them. */
    public CompletableFuture<Live.CharacterList> characters(String uuid) {
        return asker.lookUp("player/" + Asker.encodedSmall(uuid) + "?fullResult", "/players/v1/" + Asker.encoded(uuid) + "/characters", Live.CharacterList.class, Function.identity());
    }
}
