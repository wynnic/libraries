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
        return asker.picture(plainPath(kind, id), "design", design);
    }

    /**
     * A low picture of an advert from {@link Adverts#now}: its item, what somebody wants for it, and how many there are. For gear, tomes, charms and ingredients.
     * One for an item that has gone from the game is an {@link ApiException} with the type {@code /errors#unknown-item}.
     */
    public CompletableFuture<byte[]> advert(Live.AdvertV2 advert) {
        return advert(advert.item(), advert.sharedItem(), advert.type(), advert.priceKind(), advert.price(), advert.amount(), advert.split(), advert.reserved());
    }

    /** The same for an advert from {@link Adverts#nowWithPlayers}. Nothing about the player is sent, or in the picture. */
    public CompletableFuture<byte[]> advert(Live.AdvertV2WithPlayer advert) {
        return advert(advert.item(), advert.sharedItem(), advert.type(), advert.priceKind(), advert.price(), advert.amount(), advert.split(), advert.reserved());
    }

    /** The same for an advert of your own, also once it is sold or found. */
    public CompletableFuture<byte[]> advert(AdvertToDraw advert) {
        if (advert.sharedItem == null && advert.id == null) throw new IllegalArgumentException("An advert needs an item or a shared item");
        return asker.picture(advert.sharedItem == null ? plainPath(advert.kind, advert.id) : "/item-pictures/v1/shared", "item", advert.sharedItem,
                "design", "advert", "type", advert.type, "priceKind", advert.priceKind, "price", text(advert.price), "amount", text(advert.amount),
                "split", text(advert.split), "reserved", text(advert.reserved), "done", text(advert.done));
    }

    private CompletableFuture<byte[]> advert(Live.AdvertItem item, String sharedItem, String type, String priceKind, Long price, long amount, boolean split, long reserved) {
        var advert = new AdvertToDraw().item(item.kind(), item.id()).sharedItem(sharedItem).type(type).priceKind(priceKind).amount(amount).split(split).reserved(reserved);
        advert.price = price;
        return advert(advert);
    }

    private static String plainPath(String kind, String id) {
        return "/item-pictures/v1/" + Asker.encoded(kind) + "/" + Asker.encoded(id);
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }
}
