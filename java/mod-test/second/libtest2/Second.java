package libtest2;

import org.slf4j.LoggerFactory;
import placeholder.Client;
import placeholder.GuildSearch;
import placeholder.Settings;

public final class Second {
    public static void start() {
        var log = LoggerFactory.getLogger("libtest-second");
        var settings = new Settings().program("libtest-second/1.0");
        var address = System.getProperty("libtest.address");
        if (address != null) settings.apiAddress(address);
        new Client(settings).guilds().find(new GuildSearch().prefix("Aeq")).whenComplete((found, error) -> {
            if (error != null) log.error("failed", error);
            else log.info("second mod: {}; library from {}", found.get(0).name(), Client.class.getProtectionDomain().getCodeSource().getLocation());
        });
    }
}
