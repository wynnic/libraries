package libtest;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "libtest", dist = Dist.CLIENT)
public final class OnNeoForge {
    public OnNeoForge() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> Shown.tick());
    }
}
