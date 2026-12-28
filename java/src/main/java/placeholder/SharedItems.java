package placeholder;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class SharedItems {
    private final Asker asker;

    SharedItems(Asker asker) {
        this.asker = asker;
    }

    /**
     * An item that a player shared in the chat with the mod Wynntils, with its rolls. Give it only the characters of the item, never the rest of the message, which can be private.
     * The pattern that finds them in a message is in the API's docs, at {@code /docs#tag/shared-items}.
     * One that can't be read is an {@link ApiException}, with a type such as {@code /errors#broken-item}, {@code /errors#newer-format} or {@code /errors#unsupported-item}.
     */
    public CompletableFuture<Live.SharedItem> read(String characters) {
        return asker.get("/shared-items/v1", Live.SharedItem.class, Function.identity(), "item", characters);
    }
}
