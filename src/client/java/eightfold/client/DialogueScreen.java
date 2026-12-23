package eightfold.client;

import eightfold.ChoosePayload;
import eightfold.DialoguePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;

import java.util.List;

/** Menus sent by the server: a gold-trimmed slate panel with vanilla buttons and item icons. */
public class DialogueScreen extends Screen {
    private final DialoguePayload data;
    private int columns, panelW, panelH, left, top, firstRow;

    public DialogueScreen(DialoguePayload data) {
        super(data.title());
        this.data = data;
    }

    @Override
    protected void init() {
        int count = data.options().size();
        columns = count > 6 ? 2 : 1;
        int buttonW = columns == 2 ? 190 : 250;
        panelW = columns * (buttonW + 4) + 16;
        List<OrderedText> body = textRenderer.wrapLines(data.body(), panelW - 20);
        int rows = (count + columns - 1) / columns;
        panelH = 30 + body.size() * 10 + rows * 22 + 12;
        left = (width - panelW) / 2;
        top = Math.max(4, (height - panelH) / 2);
        firstRow = top + 28 + body.size() * 10;
        for (int i = 0; i < count; i++) {
            int index = i;
            addDrawableChild(ButtonWidget.builder(data.options().get(i), button -> {
                button.active = false;
                ClientPlayNetworking.send(new ChoosePayload(index));
            }).dimensions(left + 10 + (i % columns) * (buttonW + 4), firstRow + i / columns * 22, buttonW, 20).build());
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        context.fill(left - 2, top - 2, left + panelW + 2, top + panelH + 2, 0xFFD4AF37);
        context.fill(left - 1, top - 1, left + panelW + 1, top + panelH + 1, 0xFF4A2A14);
        context.fill(left, top, left + panelW, top + panelH, 0xF214161D);
        context.fill(left + 8, top + 20, left + panelW - 8, top + 21, 0x88D4AF37);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, left + panelW / 2, top + 8, 0xFFD4AF37);
        int y = top + 25;
        for (OrderedText line : textRenderer.wrapLines(data.body(), panelW - 20)) {
            context.drawTextWithShadow(textRenderer, line, left + 10, y, 0xFFC0C8D8);
            y += 10;
        }
        int buttonW = columns == 2 ? 190 : 250;
        for (int i = 0; i < data.icons().size(); i++) {
            context.drawItem(data.icons().get(i), left + 12 + (i % columns) * (buttonW + 4), firstRow + i / columns * 22 + 2);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
