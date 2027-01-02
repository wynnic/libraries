package com.wynnic;

import java.time.Instant;

/** Which entries to give in {@link Territories#states}. Leave out what you don't need. */
public final class StateSearch {
    Instant from;
    Instant to;

    /** From this time on. */
    public StateSearch from(Instant from) {
        this.from = from;
        return this;
    }

    /** Before this time. */
    public StateSearch to(Instant to) {
        this.to = to;
        return this;
    }
}
