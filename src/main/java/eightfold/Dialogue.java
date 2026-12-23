package eightfold;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-driven menus. The server keeps the actions; the client only ever sends back an index,
 * so nothing can be chosen that was not offered.
 */
public final class Dialogue {
    public static final class Menu {
        private final Text title, body;
        private final List<Text> labels = new ArrayList<>();
        private final List<ItemStack> icons = new ArrayList<>();
        private final List<Runnable> actions = new ArrayList<>();
        private Vec3d origin;

        public Menu(Text title, Text body) {
            this.title = title;
            this.body = body;
        }

        public Menu add(Text label, ItemStack icon, Runnable action) {
            labels.add(label);
            icons.add(icon);
            actions.add(action);
            return this;
        }

        public Menu add(Text label, ItemConvertible icon, Runnable action) {
            return add(label, new ItemStack(icon), action);
        }
    }

    private static final Map<UUID, Menu> OPEN = new HashMap<>();

    private Dialogue() {}

    public static void init() {
        PayloadTypeRegistry.playS2C().register(DialoguePayload.ID, DialoguePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ChoosePayload.ID, ChoosePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ChoosePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            Menu menu = OPEN.remove(player.getUuid());
            if (menu == null || !player.isAlive() || player.getPos().squaredDistanceTo(menu.origin) > 100
                    || payload.index() < 0 || payload.index() >= menu.actions.size()) {
                close(player);
                return;
            }
            menu.actions.get(payload.index()).run();
            if (!OPEN.containsKey(player.getUuid())) close(player);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> OPEN.clear());
    }

    public static void open(ServerPlayerEntity player, Menu menu) {
        menu.origin = player.getPos();
        OPEN.put(player.getUuid(), menu);
        ServerPlayNetworking.send(player, new DialoguePayload(menu.title, menu.body, menu.labels, menu.icons));
    }

    private static void close(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, new DialoguePayload(Text.empty(), Text.empty(), List.of(), List.of()));
    }
}
