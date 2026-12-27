package net.minecraft.client;

import java.util.concurrent.CompletableFuture;

/** Stands in for the game in the example of the README. Its thread is one of its own. */
public final class Minecraft {
    private static final Minecraft GAME = new Minecraft();
    public static final CompletableFuture<Void> DONE = new CompletableFuture<>();

    private Minecraft() {}

    public static Minecraft getInstance() {
        return GAME;
    }

    public void execute(Runnable task) {
        DONE.completeAsync(() -> {
            task.run();
            return null;
        });
    }
}
