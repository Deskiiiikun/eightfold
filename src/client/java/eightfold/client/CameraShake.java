package eightfold.client;

import eightfold.ShakePayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Nudges the view back and forth; every nudge is undone, so aim is not lost. */
public final class CameraShake {
    private static int ticks;
    private static float strength, last;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ShakePayload.ID, (payload, context) -> {
            ticks = payload.ticks();
            strength = payload.strength();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.isPaused()) return;
            float next = 0;
            if (ticks > 0) {
                ticks--;
                next = (ticks % 2 == 0 ? 1 : -1) * strength * Math.min(1f, ticks / 6f);
            }
            client.player.setPitch(client.player.getPitch() + next - last);
            last = next;
        });
    }
}
