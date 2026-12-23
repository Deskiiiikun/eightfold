package eightfold.client;

import eightfold.AllocatePayload;
import eightfold.Progress;
import eightfold.ProgressPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/** The constellation: five branches of stars, each ending in a keystone. */
public class CharacterScreen extends Screen {
    private static final int W = 340, H = 196;
    private static final int[] COLORS = {0xFFD84040, 0xFF3C8CF0, 0xFF46C05A, 0xFFA060E0, 0xFFD4AF37};
    private static final String[] BRANCHES = {"vanguard", "arcanist", "acrobat", "symbiosis", "bastion"};
    static ProgressPayload data = new ProgressPayload("0,0,0,0,0,0,0,0,0", List.of(), List.of());

    public CharacterScreen() {
        super(Text.translatable("screen.eightfold.character"));
    }

    @Override
    protected void init() {
        int x = (width - W) / 2, y = (height - H) / 2;
        for (int i = 0; i < 5; i++) {
            int branch = i;
            addDrawableChild(ButtonWidget.builder(Text.literal("+"),
                    b -> ClientPlayNetworking.send(new AllocatePayload(branch))).dimensions(x + 286, y + 46 + i * 24, 18, 18).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("\u2726"),
                    b -> ClientPlayNetworking.send(new AllocatePayload(10 + branch))).dimensions(x + 310, y + 46 + i * 24, 18, 18).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.eightfold.respec"),
                b -> ClientPlayNetworking.send(new AllocatePayload(-1))).dimensions(x + W - 70, y + 170, 60, 18).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        int x = (width - W) / 2, y = (height - H) / 2;
        context.fill(x - 2, y - 2, x + W + 2, y + H + 2, 0xFFD4AF37);
        context.fill(x, y, x + W, y + H, 0xF214161D);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = (width - W) / 2, y = (height - H) / 2;
        context.drawCenteredTextWithShadow(textRenderer, title, x + W / 2, y + 7, 0xFFD4AF37);
        int level = data.number(0), xp = data.number(1), keystones = data.number(7);
        int spent = 0;
        for (int i = 0; i < 5; i++) spent += data.number(2 + i);
        context.drawTextWithShadow(textRenderer,
                Text.translatable("screen.eightfold.level", level, level - spent), x + 10, y + 22, 0xFF2DD4BF);
        context.fill(x + 10, y + 34, x + W - 10, y + 40, 0xFF2A2E3D);
        int bar = level >= Progress.MAX_LEVEL ? W - 20 : (W - 20) * xp / Progress.needed(level);
        context.fill(x + 10, y + 34, x + 10 + bar, y + 40, 0xFF2DD4BF);

        int hovered = -1;
        for (int i = 0; i < 5; i++) {
            int row = y + 46 + i * 24;
            int rank = data.number(2 + i);
            context.drawTextWithShadow(textRenderer, Text.translatable("branch.eightfold." + BRANCHES[i]), x + 10, row + 5, COLORS[i]);
            for (int n = 0; n < Progress.MAX_RANK; n++) {
                int sx = x + 78 + n * 9, sy = row + 6 + ((n & 1) == 0 ? 0 : 3);
                if (n < Progress.MAX_RANK - 1) context.fill(sx + 2, row + 8, sx + 11, row + 9, n < rank - 1 ? COLORS[i] : 0xFF2A2E3D);
                context.fill(sx, sy, sx + 5, sy + 5, n < rank ? COLORS[i] : 0xFF3A3F52);
                if (n == Progress.KEYSTONE_RANK - 1) context.drawBorder(sx - 2, sy - 2, 9, 9, 0xFFD4AF37);
            }
            if ((keystones & 1 << i) != 0) context.drawBorder(x + 308, row - 2, 22, 22, 0xFFFFD75E);
            if (mouseX >= x + 310 && mouseX < x + 328 && mouseY >= row && mouseY < row + 18) hovered = i;
        }
        context.drawTextWithShadow(textRenderer, Text.translatable("screen.eightfold.keystone_hint", Progress.KEYSTONE_RANK),
                x + 10, y + 176, 0xFF8890A8);
        if (hovered >= 0) {
            context.drawTooltip(textRenderer, List.of(Text.translatable("keystone.eightfold." + BRANCHES[hovered]),
                    Text.translatable("keystone.eightfold." + BRANCHES[hovered] + ".text")), mouseX, mouseY);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
