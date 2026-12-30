package com.wynnic;

/** Which captures to give in {@link Territories#changesSince} and {@link Territories#follow}. Leave out what you don't need. */
public final class SinceSearch {
    String territory;
    String guild;
    Integer limit;

    /** Only this territory, by its exact name. */
    public SinceSearch territory(String territory) {
        this.territory = territory;
        return this;
    }

    /** Only what this guild took or lost, by its UUID. */
    public SinceSearch guild(String guild) {
        this.guild = guild;
        return this;
    }

    /** The most results to get, up to 1000. */
    public SinceSearch limit(int limit) {
        this.limit = limit;
        return this;
    }
}
