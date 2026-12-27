package placeholder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/** Holds up its thread, so never use it on the thread of the caller. */
record Folder(Path root) {
    /** Null when it isn't there. */
    byte[] read(String path) {
        if (root == null) return null;
        try {
            return Files.readAllBytes(root.resolve(path));
        } catch (IOException notThere) {
            return null;
        }
    }

    /**
     * Written beside the target and then renamed, so another program never reads half a file.
     * The answer is good all the same when this fails. It only means that it is fetched again.
     */
    void write(String path, byte[] bytes) {
        if (root == null) return;
        var target = root.resolve(path);
        var unfinished = target.resolveSibling(target.getFileName() + "." + UUID.randomUUID() + ".unfinished");
        try {
            Files.createDirectories(target.getParent());
            Files.write(unfinished, bytes);
            Files.move(unfinished, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException notWritten) {
            try {
                Files.deleteIfExists(unfinished);
            } catch (IOException stillThere) {
                // Nothing reads it.
            }
        }
    }
}
