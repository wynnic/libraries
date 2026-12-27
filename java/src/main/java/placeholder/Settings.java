package placeholder;

import java.net.http.HttpClient;
import java.time.Duration;

/** Settings of a {@link Client}. Leave out what you don't need. */
public final class Settings {
    String key;
    String program;
    Duration longestWait = Duration.ZERO;
    Duration timeout = Duration.ofSeconds(30);
    HttpClient httpClient;
    String apiAddress = About.API_ADDRESS;

    /** A key of your project. Open data needs none. Never put a secret key in a mod. */
    public Settings key(String key) {
        this.key = key;
        return this;
    }

    /** The name of your program, such as {@code my-mod/1.0}. We see it in each request. */
    public Settings program(String program) {
        this.program = program;
        return this;
    }

    /**
     * The most time that one call waits in all, at a limit or before it tries again.
     * Without it a call never waits, and you get an error that says how long to wait. At most an hour.
     */
    public Settings longestWait(Duration longestWait) {
        this.longestWait = longestWait;
        return this;
    }

    /** After how much time without a whole answer one try ends. 30 seconds unless you change it, and at most an hour. */
    public Settings timeout(Duration timeout) {
        this.timeout = timeout;
        return this;
    }

    /** Sends every request in place of our own, for example through a proxy. We never close it. With a key, it must not follow redirects: we do that, without the key. */
    public Settings httpClient(HttpClient httpClient) {
        this.httpClient = httpClient;
        return this;
    }

    /** Where the API is. You only need this for an API of your own. */
    public Settings apiAddress(String apiAddress) {
        this.apiAddress = apiAddress;
        return this;
    }
}
