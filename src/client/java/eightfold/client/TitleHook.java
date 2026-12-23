package eightfold.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screen.TitleScreen;

/** Swaps the vanilla title screen for ours. */
public final class TitleHook {
    private TitleHook() {}

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen) client.execute(() -> {
                if (client.currentScreen == screen) client.setScreen(new EightfoldTitleScreen());
            });
        });
    }
}
