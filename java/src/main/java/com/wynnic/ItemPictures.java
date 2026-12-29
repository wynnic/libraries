package com.wynnic;

import java.util.concurrent.CompletableFuture;

/**
 * Pictures that the API draws of items, as the bytes of a PNG. {@code design} is {@code card}, {@code bars} or {@code strip}, and a Card without one.
 * The art in a picture belongs to Wynncraft, and our licence doesn't cover it.
 */
public final class ItemPictures {
    private final Asker asker;

    ItemPictures(Asker asker) {
        this.asker = asker;
    }

    /** An item that a player shared from Wynntils, with its rolls. Give it only the characters of the item, as for {@link SharedItems#read}, and one that can't be drawn is the same error. */
    public CompletableFuture<byte[]> shared(String characters) {
        return shared(characters, null);
    }

    /** The same in a design of your choice. */
    public CompletableFuture<byte[]> shared(String characters, String design) {
        return asker.picture("/item-pictures/v1/shared", "item", characters, "design", design);
    }

    /** An item of the game without rolls. {@code kind} is {@code gear}, {@code tomes} or {@code charms}, and {@code id} is the item's ID in the item files. */
    public CompletableFuture<byte[]> plain(String kind, String id) {
        return plain(kind, id, null);
    }

    /** The same in a design of your choice. */
    public CompletableFuture<byte[]> plain(String kind, String id, String design) {
        return asker.picture("/item-pictures/v1/" + Asker.encoded(kind) + "/" + Asker.encoded(id), "design", design);
    }
}
