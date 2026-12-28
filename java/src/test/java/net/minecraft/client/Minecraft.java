package net.minecraft.client;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Stands in for the game in the example of the README. Its thread is one of its own. */
public final class Minecraft {
    private static final Minecraft GAME = new Minecraft();
    private static volatile CompletableFuture<Void> done;

    private Minecraft() {}

    public static Minecraft getInstance() {
        return GAME;
    }

    public static void start() {
        done = new CompletableFuture<>();
    }

    public static void awaitTask() throws Exception {
        done.get(10, TimeUnit.SECONDS);
    }

    public void execute(Runnable task) {
        done.completeAsync(() -> {
            task.run();
            return null;
        });
    }
}
