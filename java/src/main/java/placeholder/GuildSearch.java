package placeholder;

/** What to look for in {@link Guilds#find}. Give a prefix, a name or both. */
public final class GuildSearch {
    String prefix;
    String name;

    public GuildSearch prefix(String prefix) {
        this.prefix = prefix;
        return this;
    }

    /** The whole name. */
    public GuildSearch name(String name) {
        this.name = name;
        return this;
    }
}
