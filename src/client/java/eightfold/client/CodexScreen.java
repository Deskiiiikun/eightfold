package eightfold.client;

import eightfold.ModItems;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.PageTurnWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** The Eightfold Codex, read as a vanilla book: one weapon, Lord or rule to a page. */
public class CodexScreen extends Screen {
    private record Page(Item icon, Text title, Text body) {}

    private static final Identifier BOOK = Identifier.ofVanilla("textures/gui/book.png");
    private static int page;
    private final List<Page> pages = new ArrayList<>();

    public CodexScreen() {
        super(Text.translatable("screen.eightfold.codex"));
        for (List<Item> list : List.of(ModItems.WEAPONS, ModItems.KEYS)) {
            for (Item item : list) {
                String id = Registries.ITEM.getId(item).getPath();
                pages.add(new Page(item, Text.translatable("codex.eightfold.title." + id), Text.translatable("codex.eightfold.entry." + id)));
            }
        }
        rule(ModItems.DORMANT_MANACLE, "partner");
        rule(ModItems.SILK_ECHO, "reactions");
        rule(ModItems.AWAKENING_CORE, "upgrade");
    }

    private void rule(Item icon, String key) {
        pages.add(new Page(icon, Text.translatable("codex.eightfold." + key), Text.translatable("codex.eightfold." + key + ".text")));
    }

    @Override
    protected void init() {
        int x = (width - 192) / 2;
        addDrawableChild(new PageTurnWidget(x + 116, 159, true, b -> page = Math.min(pages.size() - 1, page + 1), true));
        addDrawableChild(new PageTurnWidget(x + 43, 159, false, b -> page = Math.max(0, page - 1), true));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        context.drawTexture(BOOK, (width - 192) / 2, 2, 0, 0, 192, 192);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = (width - 192) / 2;
        Page current = pages.get(page);
        String number = (page + 1) + "/" + pages.size();
        context.drawText(textRenderer, number, x + 148 - textRenderer.getWidth(number), 18, 0xFF000000, false);
        context.drawItem(new ItemStack(current.icon()), x + 36, 28);
        int line = 30;
        for (OrderedText text : textRenderer.wrapLines(current.title(), 92)) {
            context.drawText(textRenderer, text, x + 56, line, 0xFF000000, false);
            line += 10;
        }
        line = Math.max(line + 6, 52);
        for (OrderedText text : textRenderer.wrapLines(current.body(), 114)) {
            if (line > 148) break;
            context.drawText(textRenderer, text, x + 36, line, 0xFF000000, false);
            line += 9;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
