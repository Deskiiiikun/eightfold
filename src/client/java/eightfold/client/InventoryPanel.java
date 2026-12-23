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

/** The RPG side panel beside the vanilla inventory: artifact slots, stats and tabs. */
public final class InventoryPanel {
    private static final int W = 108, H = 166;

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
                draw(context, x - W - 4, y, mouseX, mouseY);
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) -> {
                int px = x - W - 4;
                if (inventory.getRecipeBookWidget().isOpen() || x < W + 4
                        || mouseX < px || mouseX >= px + W || mouseY < y || mouseY >= y + H) return true;
                for (int i = 0; i < 4; i++) {
                    int sx = px + 6 + i * 25;
                    if (mouseX >= sx && mouseX < sx + 22 && mouseY >= y + 16 && mouseY < y + 38) {
                        ClientPlayNetworking.send(new AllocatePayload(20 + i));
                    }
                }
                return false; // a click on the panel must never throw the carried stack away
            });
        });
    }

    private static ButtonWidget tab(int x, int y, String key, Runnable action) {
        return ButtonWidget.builder(Text.translatable("panel.eightfold." + key), b -> action.run())
                .dimensions(x, y, 58, 20).build();
    }

    private static void draw(DrawContext context, int x, int y, int mouseX, int mouseY) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        context.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFFD4AF37);
        context.fill(x, y, x + W, y + H, 0xF214161D);
        context.drawCenteredTextWithShadow(font, Text.translatable("panel.eightfold.artifacts"), x + W / 2, y + 5, 0xFFD4AF37);
        var data = CharacterScreen.data;
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < 4; i++) {
            int sx = x + 6 + i * 25;
            context.fill(sx, y + 16, sx + 22, y + 38, 0xFF3A3F52);
            context.fill(sx + 1, y + 17, sx + 21, y + 37, 0xFF1E212C);
            ItemStack stack = i < data.gear().size() ? data.gear().get(i) : ItemStack.EMPTY;
            if (stack.isEmpty()) continue;
            context.drawItem(stack, sx + 3, y + 19);
            if (mouseX >= sx && mouseX < sx + 22 && mouseY >= y + 16 && mouseY < y + 38) hovered = stack;
        }
        int line = y + 44;
        context.getMatrices().push();
        context.getMatrices().translate(x + 6, line, 0);
        context.getMatrices().scale(0.75f, 0.75f, 1);
        int row = 0;
        for (Text text : data.stats()) {
            context.drawTextWithShadow(font, text, 0, row, 0xFFC0C8D8);
            row += 13;
        }
        context.getMatrices().pop();
        if (!hovered.isEmpty()) context.drawItemTooltip(font, hovered, mouseX, mouseY);
    }
}
