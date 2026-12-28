package libtest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;

final class Screens {
    static Screen current(Minecraft game) { return game.screen; }
    static void show(Minecraft game, Screen screen) { game.setScreen(screen); }
    static void shoot(Minecraft game) { Screenshot.grab(game.gameDirectory, game.getMainRenderTarget(), message -> {}); }
}
