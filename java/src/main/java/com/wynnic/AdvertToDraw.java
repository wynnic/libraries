package com.wynnic;

/**
 * An advert of your own for {@link ItemPictures#advert(AdvertToDraw)}. One from {@link Adverts#now} can go in there as it is.
 * It needs an item or a shared item, a type, and either a kind of price or {@link #done}. Leave out what you don't need.
 */
public final class AdvertToDraw {
    String kind;
    String id;
    String sharedItem;
    String type;
    String priceKind;
    Long price;
    Long amount;
    Boolean split;
    Long reserved;
    Boolean done;

    /** An item by its kind, {@code gear}, {@code tomes}, {@code charms} or {@code ingredients}, and its ID in the item files. */
    public AdvertToDraw item(String kind, String id) {
        this.kind = kind;
        this.id = id;
        return this;
    }

    /** The item as a player shared it from Wynntils. Then the picture shows its rolls. Give only the characters of the item. */
    public AdvertToDraw sharedItem(String characters) {
        this.sharedItem = characters;
        return this;
    }

    /** {@code sell} or {@code buy}. */
    public AdvertToDraw type(String type) {
        this.type = type;
        return this;
    }

    /** {@code fixed} or {@code negotiable} with a price, or {@code open} without one. */
    public AdvertToDraw priceKind(String priceKind) {
        this.priceKind = priceKind;
        return this;
    }

    /** In emeralds. For one of them after {@code split(true)}, and for all of them together without it. */
    public AdvertToDraw price(long price) {
        this.price = price;
        return this;
    }

    /** How many there are. 1 if you leave it out. */
    public AdvertToDraw amount(long amount) {
        this.amount = amount;
        return this;
    }

    /** Whether somebody can take a part of them. Only what is for sale can be split. */
    public AdvertToDraw split(boolean split) {
        this.split = split;
        return this;
    }

    /** How many of them are promised to somebody. Without {@code split(true)}, all or none. */
    public AdvertToDraw reserved(long reserved) {
        this.reserved = reserved;
        return this;
    }

    /**
     * It is sold, or found by whoever looked for it. Leave out the kind of price and what is reserved then.
     * The price is now what was paid, never what was asked. Leave it out if you don't know it, and for a lot that was sold in parts.
     */
    public AdvertToDraw done() {
        this.done = true;
        return this;
    }
}
