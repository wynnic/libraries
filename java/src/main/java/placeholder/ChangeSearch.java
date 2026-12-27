package placeholder;

import java.time.Instant;

/** Which captures to give in {@link Territories#changes}. Leave out what you don't need. */
public final class ChangeSearch {
    Instant from;
    Instant to;
    String territory;
    String guild;

    /** From this time on. */
    public ChangeSearch from(Instant from) {
        this.from = from;
        return this;
    }

    /** Before this time. */
    public ChangeSearch to(Instant to) {
        this.to = to;
        return this;
    }

    /** Only this territory, by its exact name. */
    public ChangeSearch territory(String territory) {
        this.territory = territory;
        return this;
    }

    /** Only what this guild took or lost, by its UUID. */
    public ChangeSearch guild(String guild) {
        this.guild = guild;
        return this;
    }
}
