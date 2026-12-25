package eightfold.client;

import eightfold.AbilityPayload;
import eightfold.AllocatePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Artifact, ring and amulet slots beside the vanilla inventory. They work like real slots:
 * click with an item on the cursor to wear it, click with an empty cursor to take it off.
 */
public final class InventoryPanel {
    private static final int W = 50, H = 110;
    private static final String[] SLOTS = {"crown", "core", "seal", "fang", "ring", "amulet"};

    private InventoryPanel() {}

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventory)) return;
            int x = (width - 176) / 2, y = (height - 166) / 2;
            Screens.getButtons(screen).add(tab(x, y - 21, "skills", () -> client.setScreen(new CharacterScreen())));
            Screens.getButtons(screen).add(tab(x + 59, y - 21, "codex", () -> client.setScreen(new CodexScreen())));
            Screens.getButtons(screen).add(tab(x + 118, y - 21, "partner",
                    () -> ClientPlayNetworking.send(new AbilityPayload(5))));
            ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, delta) -> {
                if (inventory.getRecipeBookWidget().isOpen() || x < W + 4) return;
                draw(context, x - W - 2, y, mouseX, mouseY);
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) -> {
                int px = x - W - 2;
                if (inventory.getRecipeBookWidget().isOpen() || x < W + 4 || !Ui.over(mouseX, mouseY, px, y, W, H)) return true;
                for (int i = 0; i < SLOTS.length; i++) {
                    if (Ui.over(mouseX, mouseY, slotX(px, i), slotY(y, i), 18, 18)) {
                        ClientPlayNetworking.send(new AllocatePayload(30 + i));
                    }
                }
                return false; // a click on the panel must never throw the carried stack away
            });
        });
    }

    private static int slotX(int x, int i) {
        return x + (i < 4 ? 6 : 26);
    }

    private static int slotY(int y, int i) {
        return y + 6 + (i < 4 ? i : i - 4) * 18;
    }

    private static ButtonWidget tab(int x, int y, String key, Runnable action) {
        return ButtonWidget.builder(Text.translatable("panel.eightfold." + key), b -> action.run())
                .dimensions(x, y, 58, 20).build();
    }

    private static void draw(DrawContext context, int x, int y, int mouseX, int mouseY) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        Ui.panel(context, x, y, W, H);
        var data = CharacterScreen.data;
        List<Text> tooltip = null;
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < SLOTS.length; i++) {
            int sx = slotX(x, i), sy = slotY(y, i);
            boolean over = Ui.over(mouseX, mouseY, sx, sy, 18, 18);
            Ui.slot(context, sx, sy, over);
            ItemStack stack = i < data.gear().size() ? data.gear().get(i) : ItemStack.EMPTY;
            if (stack.isEmpty()) {
                String initial = SLOTS[i].substring(0, 1).toUpperCase(java.util.Locale.ROOT);
                context.drawText(font, initial, sx + 9 - font.getWidth(initial) / 2, sy + 5, 0xFF5A5A5A, false);
                if (over) tooltip = List.of(Text.translatable("panel.eightfold.slot." + SLOTS[i]));
            } else {
                context.drawItem(stack, sx + 1, sy + 1);
                if (over) hovered = stack;
            }
        }
        // the stat sheet sits behind one small button instead of crowding the screen
        boolean info = Ui.over(mouseX, mouseY, x + 6, y + 86, 38, 18);
        Ui.slot(context, x + 26, y + 86, info);
        context.drawText(font, "i", x + 34, y + 91, 0xFFFFFFFF, true);
        if (info) tooltip = data.stats().isEmpty() ? List.of(Text.translatable("panel.eightfold.no_stats")) : data.stats();
        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 400);
        if (!hovered.isEmpty()) context.drawItemTooltip(font, hovered, mouseX, mouseY);
        if (tooltip != null) context.drawTooltip(font, tooltip, mouseX, mouseY);
        context.getMatrices().pop();
    }
}
