package eightfold.client;

import eightfold.AllocatePayload;
import eightfold.ModItems;
import eightfold.Progress;
import eightfold.ProgressPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

/** The skill tree, laid out like the advancement screen: drag to pan, click the next node to buy it. */
public class CharacterScreen extends Screen {
    private static final int W = 252, H = 182, VIEW_H = 140, STEP = 32, ROW = 28;
    private static final String[] BRANCHES = {"vanguard", "arcanist", "acrobat", "symbiosis", "bastion"};
    private static final Identifier STONE = Identifier.ofVanilla("textures/gui/advancements/backgrounds/stone.png");
    private static final Identifier DONE = Identifier.ofVanilla("advancements/task_frame_obtained");
    private static final Identifier LOCKED = Identifier.ofVanilla("advancements/task_frame_unobtained");
    private static final Identifier KEY_DONE = Identifier.ofVanilla("advancements/challenge_frame_obtained");
    private static final Identifier KEY_LOCKED = Identifier.ofVanilla("advancements/challenge_frame_unobtained");

    static ProgressPayload data = new ProgressPayload("0,0,0,0,0,0,0,0,0", List.of(), List.of());
    private double pan;

    public CharacterScreen() {
        super(Text.translatable("screen.eightfold.character"));
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private static Item icon(int branch) {
        return switch (branch) {
            case 0 -> ModItems.FANG_SCYTHE;
            case 1 -> ModItems.RIFT_GRIMOIRE;
            case 2 -> ModItems.SHADOW_DAGGERS;
            case 3 -> ModItems.DORMANT_MANACLE;
            default -> net.minecraft.item.Items.SHIELD;
        };
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.eightfold.respec"),
                b -> ClientPlayNetworking.send(new AllocatePayload(-1))).dimensions(left() + W - 66, top() + 2, 60, 16).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        Ui.panel(context, left(), top(), W, H);
    }

    private int nodeX(int rank) {
        return left() + 38 + rank * STEP - (int) pan;
    }

    private int nodeY(int branch) {
        return top() + 22 + branch * ROW;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = left(), y = top();
        int level = data.number(0), xp = data.number(1), keystones = data.number(7), spent = 0;
        for (int i = 0; i < 5; i++) spent += data.number(2 + i);
        context.drawText(textRenderer, Text.translatable("screen.eightfold.level", level, level - spent), x + 8, y + 7, Ui.TEXT, false);

        int vx = x + 9, vy = y + 20;
        context.enableScissor(vx, vy, x + W - 9, vy + VIEW_H);
        for (int tx = -(int) (pan % 16) - 16; tx < W; tx += 16) {
            for (int ty = 0; ty < VIEW_H; ty += 16) context.drawTexture(STONE, vx + tx, vy + ty, 0, 0, 16, 16, 16, 16);
        }
        List<Text> tooltip = null;
        boolean inside = Ui.over(mouseX, mouseY, vx, vy, W - 18, VIEW_H);
        for (int i = 0; i < 5; i++) {
            int rank = data.number(2 + i), ny = nodeY(i);
            for (int n = 0; n < Progress.MAX_RANK; n++) {
                int nx = nodeX(n);
                boolean key = n == Progress.KEYSTONE_RANK - 1, owned = n < rank;
                if (n > 0) context.fill(nx - 6, ny + 12, nx, ny + 14, owned ? 0xFFFFFFFF : 0xFF000000);
                context.drawGuiTexture(key ? owned ? KEY_DONE : KEY_LOCKED : owned ? DONE : LOCKED, nx, ny, 26, 26);
                if (key) context.drawItem(new ItemStack((keystones & 1 << i) != 0 ? net.minecraft.item.Items.NETHER_STAR
                        : net.minecraft.item.Items.AMETHYST_SHARD), nx + 5, ny + 5);
                if (inside && Ui.over(mouseX, mouseY, nx, ny, 26, 26)) {
                    tooltip = key
                            ? List.of(Text.translatable("keystone.eightfold." + BRANCHES[i]),
                            Text.translatable("keystone.eightfold." + BRANCHES[i] + ".text"))
                            : List.of(Text.translatable("branch.eightfold." + BRANCHES[i]),
                            Text.literal((n + 1) + "/" + Progress.MAX_RANK));
                }
            }
        }
        // branch icons stay pinned on the left while the nodes scroll under them
        for (int i = 0; i < 5; i++) {
            context.getMatrices().push();
            context.getMatrices().translate(0, 0, 200);
            context.drawGuiTexture(DONE, vx + 1, nodeY(i), 26, 26);
            context.drawItem(new ItemStack(icon(i)), vx + 6, nodeY(i) + 5);
            context.getMatrices().pop();
            if (Ui.over(mouseX, mouseY, vx + 1, nodeY(i), 26, 26)) tooltip = List.of(Text.translatable("branch.eightfold." + BRANCHES[i]));
        }
        context.disableScissor();

        int bar = level >= Progress.MAX_LEVEL ? W - 18 : (W - 18) * xp / Progress.needed(level);
        context.fill(x + 9, y + H - 16, x + W - 9, y + H - 11, 0xFF373737);
        context.fill(x + 9, y + H - 16, x + 9 + bar, y + H - 11, 0xFF80FF20);
        if (tooltip != null) context.drawTooltip(textRenderer, tooltip, mouseX, mouseY);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        double max = 38 + Progress.MAX_RANK * STEP - (W - 18);
        pan = Math.max(0, Math.min(max, pan - dx));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        return mouseDragged(mouseX, mouseY, 0, (vertical + horizontal) * STEP, 0);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && Ui.over(mouseX, mouseY, left() + 9 + 28, top() + 20, W - 46, VIEW_H)) {
            for (int i = 0; i < 5; i++) {
                for (int n = 0; n < Progress.MAX_RANK; n++) {
                    if (!Ui.over(mouseX, mouseY, nodeX(n), nodeY(i), 26, 26)) continue;
                    int rank = data.number(2 + i);
                    if (n == rank) click(i);
                    else if (n == Progress.KEYSTONE_RANK - 1 && n < rank) click(10 + i);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void click(int action) {
        ClientPlayNetworking.send(new AllocatePayload(action));
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
