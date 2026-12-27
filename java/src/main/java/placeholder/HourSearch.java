package placeholder;

import java.time.Instant;

/** Which hours to give in {@link Worlds#hours}. Leave out what you don't need. */
public final class HourSearch {
    Instant from;
    Instant to;
    String world;

    /** From this time on. */
    public HourSearch from(Instant from) {
        this.from = from;
        return this;
    }

    /** Before this time. */
    public HourSearch to(Instant to) {
        this.to = to;
        return this;
    }

    /** Only this world, by its exact name, such as {@code EU3}. */
    public HourSearch world(String world) {
        this.world = world;
        return this;
    }
}
