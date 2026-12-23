package eightfold.client;

import eightfold.DodgePayload;
import eightfold.Eightfold;
import eightfold.ModEntities;
import eightfold.ModItems;
import eightfold.SoulWeaponItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class EightfoldClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyBinding dodge = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.eightfold.dodge", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "category.eightfold"));

        KeyBinding codex = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.eightfold.codex", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.eightfold"));
        Hud.init();
        DamageRenderer.init();
        InventoryPanel.init();
        TitleHook.init();
        Controls.init();
        MusicDirector.init();
        ClientPlayNetworking.registerGlobalReceiver(eightfold.DialoguePayload.ID, (payload, context) -> {
            if (!payload.options().isEmpty()) context.client().setScreen(new DialogueScreen(payload));
            else if (context.client().currentScreen instanceof DialogueScreen) context.client().setScreen(null);
        });
        KeyBinding character = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.eightfold.character", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.eightfold"));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
                eightfold.ProgressPayload.ID, (payload, context) -> CharacterScreen.data = payload);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (character.wasPressed()) {
                if (client.player != null) client.setScreen(new CharacterScreen());
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (codex.wasPressed()) {
                if (client.player != null) client.setScreen(new CodexScreen());
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (dodge.wasPressed()) {
                if (client.player == null) continue;
                float forward = client.player.input.movementForward;
                float side = client.player.input.movementSideways;
                float yaw = client.player.getYaw() * MathHelper.RADIANS_PER_DEGREE;
                float x = side * MathHelper.cos(yaw) - forward * MathHelper.sin(yaw);
                float z = forward * MathHelper.cos(yaw) + side * MathHelper.sin(yaw);
                ClientPlayNetworking.send(new DodgePayload(x, z));
            }
        });

        EntityRendererRegistry.register(ModEntities.SPIDER_PARTNER,
                ctx -> new EightfoldSpiderRenderer<>(ctx, "spider_partner", 0.5f));
        EntityRendererRegistry.register(ModEntities.HAVEN_NPC, HavenNpcRenderer::new);
        EntityRendererRegistry.register(ModEntities.FOREST_FANG,
                ctx -> new EightfoldSpiderRenderer<>(ctx, "forest_fang", 2.0f, true));
        EntityRendererRegistry.register(ModEntities.SKY_WEAVER,
                ctx -> new EightfoldSpiderRenderer<>(ctx, "sky_weaver", 2.0f, true));
        EntityRendererRegistry.register(ModEntities.VOLCANO_CRUSHER,
                ctx -> new EightfoldSpiderRenderer<>(ctx, "volcano_crusher", 2.3f, true));
        EntityRendererRegistry.register(ModEntities.STORM_RUNNER,
                ctx -> new EightfoldSpiderRenderer<>(ctx, "storm_runner", 1.9f, true));
        EntityRendererRegistry.register(ModEntities.FROST_QUEEN,
                ctx -> new EightfoldSpiderRenderer<>(ctx, "frost_queen", 2.4f, true));
        EntityRendererRegistry.register(ModEntities.RIFT_HUNTER,
                ctx -> new EightfoldSpiderRenderer<>(ctx, "rift_hunter", 2.1f, true));
        EntityRendererRegistry.register(ModEntities.SAND_PHARAOH,
                ctx -> new EightfoldSpiderRenderer<>(ctx, "sand_pharaoh", 2.5f, true));
        EntityRendererRegistry.register(ModEntities.ECLIPSE_EMPRESS,
                ctx -> new EightfoldSpiderRenderer<>(ctx, "eclipse_empress", 3.0f, true));
        EntityRendererRegistry.register(ModEntities.HOLLOW_SCORPION,
                ctx -> new EightfoldSpiderRenderer<>(ctx, "hollow_scorpion", 2.2f, true));
        for (var block : java.util.List.of(eightfold.ModBlocks.SILK_SEAL, eightfold.ModBlocks.BROOD_NEST)) {
            net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(block, net.minecraft.client.render.RenderLayer.getTranslucent());
        }

        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen) {
                net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(
                        net.minecraft.client.gui.widget.ButtonWidget.builder(
                                        net.minecraft.text.Text.translatable("screen.eightfold.tester"),
                                        button -> client.setScreen(new TesterScreen()))
                                .dimensions(4, 4, 110, 20).build());
            }
        });

        java.util.List<Item> tiered = new java.util.ArrayList<>(ModItems.WEAPONS);
        tiered.add(ModItems.OFFHAND_DAGGER);
        for (Item item : tiered) {
            ModelPredicateProviderRegistry.register(item, Eightfold.id("tier"),
                    (stack, world, entity, seed) -> SoulWeaponItem.tier(stack) / 5f);
        }
    }
}
