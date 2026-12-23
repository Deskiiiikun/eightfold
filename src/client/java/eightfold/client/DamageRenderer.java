package eightfold.client;

import eightfold.DamagePayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Short-lived numbers that float up from whatever was hit, coloured by element. */
public final class DamageRenderer {
    private static final class Number {
        Vec3d pos;
        String text;
        int color, age;
        boolean big;
    }

    private static final List<Number> NUMBERS = new ArrayList<>();

    private DamageRenderer() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(DamagePayload.ID, (payload, context) -> {
            if (context.client().world == null) return;
            Entity entity = context.client().world.getEntityById(payload.entity());
            if (entity == null) return;
            Number n = new Number();
            var random = context.client().world.random;
            n.pos = entity.getPos().add((random.nextDouble() - 0.5) * entity.getWidth(),
                    entity.getHeight() * 0.9 + random.nextDouble() * 0.3, (random.nextDouble() - 0.5) * entity.getWidth());
            n.text = String.valueOf(Math.max(1, Math.round(payload.amount()))) + (payload.big() ? "!" : "");
            n.color = 0xFF000000 | payload.color();
            n.big = payload.big();
            NUMBERS.add(n);
            if (NUMBERS.size() > 60) NUMBERS.remove(0);
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world == null) NUMBERS.clear();
            if (client.isPaused()) return;
            NUMBERS.removeIf(n -> ++n.age > 22);
            NUMBERS.forEach(n -> n.pos = n.pos.add(0, 0.035, 0));
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (NUMBERS.isEmpty() || context.consumers() == null) return;
            TextRenderer font = MinecraftClient.getInstance().textRenderer;
            MatrixStack matrices = context.matrixStack();
            Vec3d camera = context.camera().getPos();
            for (Number n : NUMBERS) {
                matrices.push();
                matrices.translate(n.pos.x - camera.x, n.pos.y - camera.y, n.pos.z - camera.z);
                matrices.multiply(context.camera().getRotation());
                float size = n.big ? 0.042f : 0.028f;
                matrices.scale(size, -size, size);
                font.draw(n.text, -font.getWidth(n.text) / 2f, 0, n.color, true, matrices.peek().getPositionMatrix(),
                        context.consumers(), TextRenderer.TextLayerType.SEE_THROUGH, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
                matrices.pop();
            }
        });
    }
}
