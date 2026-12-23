package eightfold.client;

import eightfold.Eightfold;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Title screen: pixel wordmark with a spider on it, left-hand menu, drifting silk spores and your own face. */
public class EightfoldTitleScreen extends Screen {
    private static final String[][] LETTERS = {
            {"#####", "#....", "#....", "####.", "#....", "#....", "#####"},   // E
            {"###", ".#.", ".#.", ".#.", ".#.", ".#.", "###"},                 // I
            {".####", "#....", "#....", "#.###", "#...#", "#...#", ".###."},   // G
            {"#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"},   // H
            {"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."},   // T
            {"#####", "#....", "#....", "####.", "#....", "#....", "#...."},   // F
            {".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."},   // O
            {"#....", "#....", "#....", "#....", "#....", "#....", "#####"},   // L
            {"####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."}};  // D
    private static final String[] SPIDER = {
            "#.........#", ".#..###..#.", "..#####.#..", "##.#t#t#.##", "...#####...", "..#.###.#..", ".#.......#."};

    public EightfoldTitleScreen() {
        super(Text.literal("Eightfold"));
    }

    @Override
    protected void init() {
        int x = 24, y = height / 2 - 20;
        button(x, y, "menu.singleplayer", () -> client.setScreen(new SelectWorldScreen(this)));
        button(x, y + 24, "menu.multiplayer", () -> client.setScreen(new MultiplayerScreen(this)));
        button(x, y + 48, "menu.options", () -> client.setScreen(new OptionsScreen(this, client.options)));
        button(x, y + 72, "menu.quit", () -> client.scheduleStop());
    }

    private void button(int x, int y, String key, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.translatable(key), b -> action.run()).dimensions(x, y, 150, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        renderPanoramaBackground(context, delta);
        context.fillGradient(0, 0, width, height, 0x88101824, 0xE014161D);
        context.fill(0, 0, 198, height, 0x9914161D);
        context.fill(198, 0, 199, height, 0xFFD4AF37);
        long time = Util.getMeasuringTimeMs();
        for (int i = 0; i < 70; i++) {
            double speed = 8 + i % 7 * 3;
            int sx = (int) ((i * 97.3 + Math.sin(time / 1500.0 + i) * 14) % width);
            int sy = (int) (height - (time / 1000.0 * speed + i * 53.7) % height);
            int size = 1 + i % 3 / 2;
            context.fill(sx, sy, sx + size, sy + size, i % 4 == 0 ? 0x88D4AF37 : 0x882DD4BF);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        wordmark(context);
        context.drawTextWithShadow(textRenderer, Text.translatable("title.eightfold.tagline"), 24, height / 2 - 34, 0xFF2DD4BF);
        context.drawTextWithShadow(textRenderer, Text.literal("Eightfold 2.0 \u00b7 Minecraft 1.21.1"), 6, height - 12, 0xFF8890A8);
        card(context);
    }

    private void wordmark(DrawContext context) {
        int cells = 0;
        for (String[] letter : LETTERS) cells += letter[0].length() + 1;
        int s = Math.max(2, Math.min(5, (width - 48) / cells));
        int x = 24, y = 34;
        for (String[] letter : LETTERS) {
            for (int row = 0; row < 7; row++) {
                for (int col = 0; col < letter[row].length(); col++) {
                    if (letter[row].charAt(col) != '#') continue;
                    int px = x + col * s, py = y + row * s;
                    context.fill(px + 2, py + 2, px + s + 2, py + s + 2, 0xFF2A1808);
                    context.fill(px, py, px + s, py + s, row < 2 ? 0xFFFFE38A : row < 5 ? 0xFFD4AF37 : 0xFF9A7420);
                }
            }
            x += (letter[0].length() + 1) * s;
        }
        int sx = 24 + cells * s / 2 - 11;
        for (int row = 0; row < SPIDER.length; row++) {
            for (int col = 0; col < SPIDER[row].length(); col++) {
                char c = SPIDER[row].charAt(col);
                if (c != '.') context.fill(sx + col * 2, y - 15 + row * 2, sx + col * 2 + 2, y - 13 + row * 2,
                        c == 't' ? 0xFF2DD4BF : 0xFF0C0D12);
            }
        }
    }

    private void card(DrawContext context) {
        if (width < 380) return;
        int x = width - 126, y = height / 2 - 40;
        context.fill(x - 1, y - 1, x + 111, y + 131, 0xFFD4AF37);
        context.fill(x, y, x + 110, y + 130, 0xE814161D);
        PlayerSkinDrawer.draw(context, client.getSkinProvider().getSkinTextures(client.getGameProfile()), x + 31, y + 10, 48);
        context.drawCenteredTextWithShadow(textRenderer, client.getSession().getUsername(), x + 55, y + 66, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("title.eightfold.rank"), x + 55, y + 79, 0xFFD4AF37);
        context.drawTexture(Eightfold.id("textures/gui/partner_icon.png"), x + 39, y + 94, 0, 0, 32, 32, 32, 32);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
