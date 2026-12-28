package libtest2;

import net.fabricmc.api.ClientModInitializer;

public final class OnFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Second.start();
    }
}
