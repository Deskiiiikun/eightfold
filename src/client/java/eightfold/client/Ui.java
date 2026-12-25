package eightfold.client;

import net.minecraft.client.gui.DrawContext;

/** The vanilla inventory look: grey bevelled panels and 18px slots, drawn so they scale to any size. */
public final class Ui {
    public static final int TEXT = 0xFF404040;

    private Ui() {}

    public static void panel(DrawContext context, int x, int y, int w, int h) {
        context.fill(x + 2, y, x + w - 2, y + h, 0xFF000000);
        context.fill(x, y + 2, x + w, y + h - 2, 0xFF000000);
        context.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF000000);
        context.fill(x + 2, y + 1, x + w - 3, y + 3, 0xFFFFFFFF);
        context.fill(x + 1, y + 2, x + 3, y + h - 3, 0xFFFFFFFF);
        context.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, 0xFF555555);
        context.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, 0xFF555555);
        context.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6);
    }

    /** An 18x18 slot; (x, y) is its outer corner, the item goes at (x+1, y+1). */
    public static void slot(DrawContext context, int x, int y, boolean hovered) {
        context.fill(x, y, x + 17, y + 17, 0xFF373737);
        context.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        context.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
        if (hovered) context.fill(x + 1, y + 1, x + 17, y + 17, 0x80FFFFFF);
    }

    public static boolean over(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }
}
