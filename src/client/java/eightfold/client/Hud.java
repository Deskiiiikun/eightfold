package eightfold.client;

import eightfold.StatusPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;

/** Slim sync bar and dodge pip above the hotbar. Nothing is drawn near the crosshair. */
public final class Hud {
    private static int sync, overdrive, dodge;

    private Hud() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(StatusPayload.ID, (payload, context) -> {
            sync = payload.sync();
            overdrive = payload.overdrive();
            dodge = payload.dodge();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> sync = overdrive = dodge = 0);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.isPaused()) return;
            if (overdrive > 0) overdrive--;
            if (dodge > 0) dodge--;
        });
        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden || client.player.isSpectator()) return;
            int x = context.getScaledWindowWidth() / 2 - 60;
            int y = context.getScaledWindowHeight() - 68;
            context.fill(x - 1, y - 1, x + 101, y + 5, 0xFFD4AF37);
            context.fill(x, y, x + 100, y + 4, 0xFF14161D);
            int width = overdrive > 0 ? overdrive * 100 / 240 : sync;
            context.fill(x, y, x + width, y + 4, overdrive > 0 ? 0xFFFFD75E : 0xFF2DD4BF);
            context.fill(x, y, x + width, y + 1, 0x66FFFFFF);
            // dodge pip fills up as the cooldown runs out
            int px = x + 108;
            context.fill(px - 1, y - 4, px + 9, y + 6, dodge == 0 ? 0xFFD4AF37 : 0xFF50546C);
            context.fill(px, y - 3, px + 8, y + 5, 0xFF14161D);
            int fill = 8 - Math.min(8, dodge * 8 / 50);
            context.fill(px, y + 5 - fill, px + 8, y + 5, dodge == 0 ? 0xFF2DD4BF : 0xFF14706A);
        });
    }
}
