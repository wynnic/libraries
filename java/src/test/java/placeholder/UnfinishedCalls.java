package placeholder;

import java.time.Duration;

/** A program that ends while one call waits at a limit, and after it cancelled another one. */
final class UnfinishedCalls {
    private UnfinishedCalls() {}

    public static void main(String[] address) throws InterruptedException {
        var api = new Client(new Settings().apiAddress(address[0]).longestWait(Duration.ofSeconds(60)));
        api.guilds().get("waits");
        Thread.sleep(1500);
        var cancelled = api.guilds().get("cancelled");
        Thread.sleep(500);
        cancelled.cancel(true);
    }
}
