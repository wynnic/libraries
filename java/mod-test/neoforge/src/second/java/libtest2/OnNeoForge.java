package libtest2;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = "libtest_second", dist = Dist.CLIENT)
public final class OnNeoForge {
    public OnNeoForge() {
        Second.start();
    }
}
