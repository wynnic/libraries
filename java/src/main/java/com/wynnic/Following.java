package com.wynnic;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongFunction;

/** A loop that {@link Territories#follow} began. It goes on until you close it or an error ends it. It doesn't keep your program running. */
public final class Following implements AutoCloseable {
    /** Milliseconds before it asks again after an empty page, at the least. */
    private static final long BETWEEN_ASKING = 10_000;

    private final Asker asker;
    private final LongFunction<CompletableFuture<Void>> pauses;
    private final String path;
    private final String[] query;
    private final Consumer<? super Live.TerritoryChangePage> each;
    private final Consumer<? super Throwable> failed;
    private Runnable stop = () -> {};
    private volatile boolean isClosed;

    /** `query` begins with the name and the value of the place. */
    Following(Asker asker, LongFunction<CompletableFuture<Void>> pauses, String path, String[] query, Consumer<? super Live.TerritoryChangePage> each, Consumer<? super Throwable> failed) {
        this.asker = asker;
        this.pauses = pauses;
        this.path = path;
        this.query = query;
        this.each = each;
        this.failed = failed;
        ask();
    }

    /** Ends the loop, also while it asks or waits. No other page comes after that, but a function of yours that is running goes on to its end. */
    @Override
    public synchronized void close() {
        isClosed = true;
        stop.run();
    }

    private void ask() {
        if (isClosed) return;
        CompletableFuture<Live.TerritoryChangePage> asking = asker.get(path, Live.TerritoryChangePage.class, Function.identity(), query);
        stopWith(() -> asking.cancel(true));
        asking.whenCompleteAsync((page, error) -> {
            if (isClosed) return;
            try {
                if (error != null) throw error;
                each.accept(page);
                var kept = asker.keptFor(path, query);
                query[1] = page.next();
                if (page.data().isEmpty()) pause(kept);
                else ask();
            } catch (Throwable thrown) {
                close();
                failed.accept(thrown);
            }
        });
    }

    /** `kept` is for how long the empty page is given from memory. */
    private void pause(long kept) {
        var pause = pauses.apply(Math.max(BETWEEN_ASKING, kept) + ThreadLocalRandom.current().nextLong(1000, 2001));
        stopWith(() -> pause.complete(null));
        pause.thenRunAsync(this::ask);
    }

    private synchronized void stopWith(Runnable stop) {
        this.stop = stop;
        if (isClosed) stop.run();
    }
}
