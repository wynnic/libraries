package com.wynnic;

import java.net.URI;

/**
 * Our API is full or can't be reached, so a lookup has no answer now. Wait, or let your program ask Wynncraft at {@link #address}: this library never does.
 * Only lookups fail with it: {@link Guilds#members}, {@link PlayerPictures#get} and everything in {@link Players}. A refused key or an unknown player is an {@link ApiException} there too.
 * The cause is the {@link ApiException} or {@link NoAnswerException} behind it.
 */
public final class BusyException extends RuntimeException {
    private static final String WYNNCRAFT = "https://api.wynncraft.com/v3/";

    private final Long seconds;
    private final URI address;

    private BusyException(Long seconds, URI address, Throwable cause) {
        super("The API can't answer now." + (seconds == null ? "" : " Try again in " + seconds + " s."), cause);
        this.seconds = seconds;
        this.address = address;
    }

    /** The same error, unless it is one that Wynncraft can help with. `atWynncraft` comes after the version in its address. */
    static Throwable orSame(Throwable error, String atWynncraft) {
        var no = error instanceof ApiException answered ? answered : null;
        var isBusy = error instanceof NoAnswerException || no != null && (no.status() == 429 || no.status() >= 500);
        return isBusy ? new BusyException(no == null ? null : no.seconds(), URI.create(WYNNCRAFT + atWynncraft), error) : error;
    }

    /** Finds it in the error that a call gave you, also inside a {@link java.util.concurrent.CompletionException}. Null when it was something else, or nothing. */
    public static BusyException in(Throwable error) {
        for (var one = error; one != null; one = one.getCause()) if (one instanceof BusyException busy) return busy;
        return null;
    }

    /** How long to wait before you ask us again. Null when nobody knows, such as without a connection: then wait a minute. */
    public Long seconds() {
        return seconds;
    }

    /** Where Wynncraft answers the same question, in a form of its own. For a picture, it has what is in it, but no picture. It has the name or UUID that you asked for, so don't log it. Never send your key there. */
    public URI address() {
        return address;
    }
}
