package placeholder;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;

public final class Months {
    private final Asker asker;
    private final Asker data;

    /** The files of a month are at the address of the data files, which has no limit and gets no key. */
    Months(Asker asker, Asker data) {
        this.asker = asker;
        this.data = data;
    }

    /** Every finished month with the names of its files, newest first. */
    public CompletableFuture<List<Live.Month>> all() {
        return asker.get("/months/v1", Live.MonthList.class, Live.MonthList::data);
    }

    /**
     * One file of a month as text, already unpacked: CSV, or JSON if its name ends with that. For example {@code file("2026-12", 1, "changes.csv.gz")}.
     * It is compared with the SHA-256 in the manifest of the month.
     */
    public CompletableFuture<String> file(String month, int revision, String name) {
        var waited = new AtomicLong();
        var folder = "/months/v1/" + Asker.encoded(month) + "/" + revision;
        var path = folder + "/" + Asker.encoded(name);
        var manifest = data.bytes(folder + "/manifest.json", (body) -> {
            Asker.json(body, Live.Month.class);
            return body;
        }, waited, true);
        var packed = name.equals("manifest.json")
                ? manifest
                : manifest.thenCompose((listed) -> data.bytes(path, (body) -> {
                            if (!Bytes.sha256(body).equals(checksumIn(Asker.json(listed, Live.Month.class), name))) throw new IllegalStateException(name + " doesn't match its SHA-256");
                            return body;
                        }, waited, true));
        return Asker.own(packed.thenApplyAsync((body) -> Bytes.text(name.endsWith(".gz") ? Bytes.unpacked(body) : body)));
    }

    /** Empty when the manifest doesn't list the file. That fits no file. */
    private static String checksumIn(Live.Month manifest, String name) {
        return manifest.files().stream().filter((file) -> file.path().endsWith("/" + name)).map(Live.MonthFile::sha256).findFirst().orElse("");
    }
}
