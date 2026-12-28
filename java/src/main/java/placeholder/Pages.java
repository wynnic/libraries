package placeholder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Results that come in pages. Nothing is asked before you call one of the methods that give a future, and the next page is only asked for when
 * the one before it is read. What you give those methods runs on another thread, for one result at a time. If it throws, the future fails with that.
 * Cancel the future and no further page is asked for.
 *
 * @param <Item> One result.
 * @param <Page> A page, which can say more than its results.
 */
public final class Pages<Item, Page> {
    /** How to read a kind of page. `largest` is how many results the API gives in one at most. */
    record Kind<Item, Page>(Class<Page> type, Function<Page, List<Item>> items, Function<Page, String> next, int largest, boolean needsKey) {
        Kind(Class<Page> type, Function<Page, List<Item>> items, Function<Page, String> next, int largest) {
            this(type, items, next, largest, false);
        }
    }

    private final Asker asker;
    private final Kind<Item, Page> kind;
    private final String path;
    private final String[] query;
    private final long limit;
    private final String after;

    Pages(Asker asker, Kind<Item, Page> kind, String path, String... query) {
        this(asker, kind, path, query, Long.MAX_VALUE, null);
    }

    private Pages(Asker asker, Kind<Item, Page> kind, String path, String[] query, long limit, String after) {
        this.asker = asker;
        this.kind = kind;
        this.path = path;
        this.query = query;
        this.limit = limit;
        this.after = after;
    }

    /** The same, but at most this many results in all. Without it you get everything there is. */
    public Pages<Item, Page> limit(long limit) {
        if (limit < 1) throw new IllegalArgumentException("limit is at least 1");
        return new Pages<>(asker, kind, path, query, limit, after);
    }

    /** The same, but from after a page on: give the {@code next} that it had. */
    public Pages<Item, Page> after(String next) {
        return new Pages<>(asker, kind, path, query, limit, next);
    }

    /** All results in one list. */
    public CompletableFuture<List<Item>> toList() {
        var all = new ArrayList<Item>();
        return read((page) -> all.addAll(kind.items.apply(page)) || true, all);
    }

    /** One result after the other. */
    public CompletableFuture<Void> forEach(Consumer<? super Item> each) {
        return read((page) -> {
            kind.items.apply(page).forEach(each);
            return true;
        }, null);
    }

    /** One result after the other, until you give false. */
    public CompletableFuture<Void> forEachWhile(Predicate<? super Item> goOn) {
        return read((page) -> kind.items.apply(page).stream().allMatch(goOn), null);
    }

    /** Whole pages, for what a page says besides its results. */
    public CompletableFuture<Void> forEachPage(Consumer<? super Page> each) {
        return read((page) -> {
            each.accept(page);
            return true;
        }, null);
    }

    private <Result> CompletableFuture<Result> read(Predicate<Page> goOn, Result result) {
        var done = new CompletableFuture<Result>();
        readFrom(after, limit, goOn, result, done);
        return done;
    }

    private <Result> void readFrom(String after, long left, Predicate<Page> goOn, Result result, CompletableFuture<Result> done) {
        var asked = new ArrayList<>(List.of("limit", Long.toString(Math.min(left, kind.largest))));
        asked.add("after");
        asked.add(after);
        asked.addAll(Arrays.asList(this.query));
        var query = asked.toArray(String[]::new);
        var asking = kind.needsKey ? asker.getWithKey(path, kind.type, Function.identity(), query) : asker.get(path, kind.type, Function.identity(), query);
        // Async, because a kept page is there at once, and would be read on the thread of the caller.
        asking.whenCompleteAsync((page, error) -> {
            if (error != null) {
                done.completeExceptionally(error);
                return;
            }
            if (done.isDone()) return;
            try {
                var more = goOn.test(page);
                var next = kind.next.apply(page);
                var rest = left - kind.items.apply(page).size();
                if (more && next != null && rest > 0 && !done.isDone()) readFrom(next, rest, goOn, result, done);
                else done.complete(result);
            } catch (Throwable thrown) {
                done.completeExceptionally(thrown);
            }
        });
    }
}
