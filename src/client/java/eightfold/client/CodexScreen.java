package eightfold.client;

import eightfold.ModItems;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.List;

/** The Eightfold Codex: dark slate panel, gold trim, a tab strip and one card per entry. */
public class CodexScreen extends Screen {
    private static final int W = 300, H = 204;
    private static final int SLATE = 0xF214161D, CARD = 0xFF1E212C, GOLD = 0xFFD4AF37, TEAL = 0xFF2DD4BF;
    private static final String[] TABS = {"weapons", "lords", "elements"};
    private int tab;
    private int selected;

    public CodexScreen() {
        super(Text.translatable("screen.eightfold.codex"));
    }

    private List<Item> items() {
        return tab == 0 ? ModItems.WEAPONS : ModItems.KEYS;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private void frame(DrawContext context, int x, int y, int w, int h, int border, int fill) {
        context.fill(x, y, x + w, y + h, border);
        context.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta); // background blur
        int x = left(), y = top();
        frame(context, x - 2, y - 2, W + 4, H + 4, 0xFF4A2A14, GOLD);
        frame(context, x, y, W, H, GOLD, SLATE);
        context.drawCenteredTextWithShadow(textRenderer, title, x + W / 2, y + 7, GOLD);
        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 8 + i * 96;
            boolean hover = mouseX >= tx && mouseX < tx + 92 && mouseY >= y + 20 && mouseY < y + 36;
            frame(context, tx, y + 20, 92, 16, i == tab || hover ? GOLD : 0xFF3A3F52, i == tab ? 0xFF2A2E3D : CARD);
            context.drawCenteredTextWithShadow(textRenderer, Text.translatable("codex.eightfold.tab." + TABS[i]),
                    tx + 46, y + 24, i == tab ? TEAL : 0xFFC0C8D8);
        }
        if (tab < 2) {
            List<Item> items = items();
            for (int i = 0; i < items.size(); i++) {
                int sx = x + 12 + i % 5 * 56, sy = y + 44 + i / 5 * 30;
                boolean hover = mouseX >= sx && mouseX < sx + 52 && mouseY >= sy && mouseY < sy + 26;
                frame(context, sx, sy, 52, 26, i == selected || hover ? GOLD : 0xFF3A3F52, CARD);
                context.drawItem(new ItemStack(items.get(i)), sx + 18, sy + 5);
            }
            Item item = items.get(selected);
            String id = Registries.ITEM.getId(item).getPath();
            frame(context, x + 8, y + 108, W - 16, 88, 0xFF3A3F52, CARD);
            context.drawItem(new ItemStack(item), x + 16, y + 116);
            context.drawTextWithShadow(textRenderer, Text.translatable("codex.eightfold.title." + id), x + 40, y + 120, TEAL);
            int line = y + 140;
            for (OrderedText text : textRenderer.wrapLines(Text.translatable("codex.eightfold.entry." + id), W - 36)) {
                context.drawTextWithShadow(textRenderer, text, x + 16, line, 0xFFC0C8D8);
                line += 11;
            }
        } else {
            card(context, 0, ModItems.DORMANT_MANACLE, "partner");
            card(context, 1, ModItems.SILK_ECHO, "reactions");
            card(context, 2, ModItems.AWAKENING_CORE, "upgrade");
        }
    }

    private void card(DrawContext context, int index, Item icon, String key) {
        int x = left() + 8, y = top() + 42 + index * 53;
        frame(context, x, y, W - 16, 50, 0xFF3A3F52, CARD);
        frame(context, x + 5, y + 5, 24, 24, GOLD, SLATE);
        context.drawItem(new ItemStack(icon), x + 9, y + 9);
        context.drawTextWithShadow(textRenderer, Text.translatable("codex.eightfold." + key), x + 36, y + 5, TEAL);
        int line = y + 17;
        for (OrderedText text : textRenderer.wrapLines(Text.translatable("codex.eightfold." + key + ".text"), W - 58)) {
            if (line > y + 40) break;
            context.drawTextWithShadow(textRenderer, text, x + 36, line, 0xFFC0C8D8);
            line += 10;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < TABS.length; i++) {
            int tx = left() + 8 + i * 96;
            if (button == 0 && mouseX >= tx && mouseX < tx + 92 && mouseY >= top() + 20 && mouseY < top() + 36) {
                tab = i;
                selected = 0;
                client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1f));
                return true;
            }
        }
        for (int i = 0; tab < 2 && button == 0 && i < items().size(); i++) {
            int sx = left() + 12 + i % 5 * 56, sy = top() + 44 + i / 5 * 30;
            if (mouseX >= sx && mouseX < sx + 52 && mouseY >= sy && mouseY < sy + 26) {
                selected = i;
                client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1f));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
