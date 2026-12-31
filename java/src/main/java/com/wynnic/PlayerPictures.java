package com.wynnic;

import java.util.concurrent.CompletableFuture;

/**
 * Pictures that the API draws of players. It needs a key, and an owner of your project has to accept the rules for data about players first.
 * When our API is full or can't be reached, a call fails with a {@link BusyException}.
 */
public final class PlayerPictures {
    private final Asker asker;

    PlayerPictures(Asker asker) {
        this.asker = asker;
    }

    /**
     * One player as Wynncraft shows them right now, as the bytes of a PNG: their skin, ranks, guild, totals, raids and highest characters.
     * The library doesn't keep it, so each call asks for a new one. Give it a description for people who can't see it, from {@link Players#get} and {@link Players#characters}.
     * The art in it belongs to Wynncraft, and our licence doesn't cover it.
     */
    public CompletableFuture<byte[]> get(String uuid) {
        return asker.lookUpPicture("player/" + Asker.encodedSmall(uuid) + "?fullResult", "/player-pictures/v1/" + Asker.encoded(uuid));
    }
}
