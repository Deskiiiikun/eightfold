package eightfold.client;

import eightfold.AllocatePayload;
import eightfold.Progress;
import eightfold.ProgressPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Level, the five skill branches and the four artifact slots. */
public class CharacterScreen extends Screen {
    private static final int W = 300, H = 200;
    private static final int[] COLORS = {0xFFD84040, 0xFF3C8CF0, 0xFF46C05A, 0xFFA060E0, 0xFFD4AF37};
    private static final String[] BRANCHES = {"vanguard", "arcanist", "acrobat", "symbiosis", "bastion"};
    static ProgressPayload data = new ProgressPayload(0, 0, "0,0,0,0,0", ";;;");

    public CharacterScreen() {
        super(Text.translatable("screen.eightfold.character"));
    }

    private void frame(DrawContext context, int x, int y, int w, int h, int border, int fill) {
        context.fill(x, y, x + w, y + h, border);
        context.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = (width - W) / 2, y = (height - H) / 2;
        frame(context, x - 2, y - 2, W + 4, H + 4, 0xFF4A2A14, 0xFFD4AF37);
        frame(context, x, y, W, H, 0xFFD4AF37, 0xF214161D);
        context.drawCenteredTextWithShadow(textRenderer, title, x + W / 2, y + 7, 0xFFD4AF37);

        String[] ranks = data.ranks().split(",");
        int spent = 0;
        for (String r : ranks) spent += Integer.parseInt(r);
        context.drawTextWithShadow(textRenderer,
                Text.translatable("screen.eightfold.level", data.level(), data.level() - spent), x + 10, y + 22, 0xFF2DD4BF);
        frame(context, x + 10, y + 34, W - 20, 6, 0xFF3A3F52, 0xFF1E212C);
        int bar = data.level() >= Progress.MAX_LEVEL ? W - 22 : (W - 22) * data.xp() / Progress.needed(data.level());
        context.fill(x + 11, y + 35, x + 11 + bar, y + 39, 0xFF2DD4BF);

        for (int i = 0; i < 5; i++) {
            int row = y + 46 + i * 22;
            int rank = Integer.parseInt(ranks[i]);
            context.drawTextWithShadow(textRenderer, Text.translatable("branch.eightfold." + BRANCHES[i]), x + 10, row + 5, COLORS[i]);
            for (int n = 0; n < Progress.MAX_RANK; n++) {
                context.fill(x + 76 + n * 7, row + 4, x + 81 + n * 7, row + 14, n < rank ? COLORS[i] : 0xFF2A2E3D);
            }
            button(context, x + 220, row + 1, "+", mouseX, mouseY);
        }
        button(context, x + 220, y + 170, "R", mouseX, mouseY);

        String[] gear = data.gear().split(";", -1);
        for (int i = 0; i < 4; i++) {
            int sy = y + 46 + i * 30;
            frame(context, x + 258, sy, 26, 26, 0xFFD4AF37, 0xFF1E212C);
            if (i < gear.length && !gear[i].isEmpty()) {
                ItemStack stack = new ItemStack(Registries.ITEM.get(Identifier.of(gear[i])));
                context.drawItem(stack, x + 263, sy + 5);
                if (mouseX >= x + 258 && mouseX < x + 284 && mouseY >= sy && mouseY < sy + 26) {
                    context.drawItemTooltip(textRenderer, stack, mouseX, mouseY);
                }
            }
        }
    }

    private void button(DrawContext context, int x, int y, String label, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 16;
        frame(context, x, y, 18, 16, hover ? 0xFFD4AF37 : 0xFF3A3F52, 0xFF1E212C);
        context.drawCenteredTextWithShadow(textRenderer, label, x + 9, y + 4, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (width - W) / 2, y = (height - H) / 2;
        if (button == 0 && mouseX >= x + 220 && mouseX < x + 238) {
            for (int i = 0; i < 5; i++) {
                if (mouseY >= y + 47 + i * 22 && mouseY < y + 63 + i * 22) {
                    ClientPlayNetworking.send(new AllocatePayload(i));
                    return true;
                }
            }
            if (mouseY >= y + 170 && mouseY < y + 186) {
                ClientPlayNetworking.send(new AllocatePayload(-1));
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
