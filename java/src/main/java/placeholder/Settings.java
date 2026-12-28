package placeholder;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;

/** Settings of a {@link Client}. Leave out what you don't need. */
public final class Settings {
    String key;
    String program;
    Duration longestWait = Duration.ZERO;
    Duration timeout = Duration.ofSeconds(30);
    int moreTries = 2;
    HttpClient httpClient;
    String apiAddress = About.API_ADDRESS;
    String dataAddress = About.DATA_ADDRESS;
    Path folder;

    /** A key of your project. Open data needs none. A program that others download gets a public key. A secret key is only for your own server: never put it in a mod. */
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

    /**
     * How often it asks again after a lost connection, 429, 502, 503 or 504. 2 unless you choose 1 or 0.
     * When a connection closes without a single byte, Java itself can ask a few more times. We can't turn that off, and then we don't ask again.
     */
    public Settings moreTries(int moreTries) {
        this.moreTries = moreTries;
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

    /** Where the data files are. */
    public Settings dataAddress(String dataAddress) {
        this.dataAddress = dataAddress;
        return this;
    }

    /** A folder where data files are kept too, for after a restart or when their address doesn't answer. It is made when it isn't there. */
    public Settings folder(Path folder) {
        this.folder = folder;
        return this;
    }
}
