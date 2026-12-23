package eightfold.client;

import eightfold.ArtifactItem;
import eightfold.Tester;
import eightfold.TesterPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Everything a tester needs, in three columns of ordinary Minecraft buttons. */
public class TesterScreen extends Screen {
    private static final String[] BOSSES = {"forest_fang", "sky_weaver", "volcano_crusher", "storm_runner",
            "frost_queen", "rift_hunter", "sand_pharaoh", "eclipse_empress", "hollow_scorpion"};

    public TesterScreen() {
        super(Text.translatable("screen.eightfold.tester"));
    }

    private void add(int column, int row, Text label, int action, int arg, boolean close) {
        addDrawableChild(ButtonWidget.builder(label, button -> {
            ClientPlayNetworking.send(new TesterPayload(action, arg));
            if (close) close();
        }).dimensions(width / 2 - 196 + column * 132, 34 + row * 20, 128, 18).build());
    }

    @Override
    protected void init() {
        for (int i = 0; i < BOSSES.length; i++) {
            add(0, i, Text.translatable("entity.eightfold." + BOSSES[i]), Tester.ARENA, i, true);
        }
        for (int i = 0; i < ArtifactItem.SETS.length; i++) {
            add(1, i, Text.translatable("set.eightfold." + ArtifactItem.SETS[i]), Tester.ARTIFACT_SET, i, false);
        }
        add(2, 0, Text.translatable("tester.eightfold.weapons", 1), Tester.WEAPONS, 1, false);
        add(2, 1, Text.translatable("tester.eightfold.weapons", 3), Tester.WEAPONS, 3, false);
        add(2, 2, Text.translatable("tester.eightfold.weapons", 5), Tester.WEAPONS, 5, false);
        add(2, 3, Text.translatable("tester.eightfold.items"), Tester.ITEMS, 0, false);
        add(2, 4, Text.translatable("tester.eightfold.level"), Tester.MAX_LEVEL, 0, false);
        add(2, 5, Text.translatable("tester.eightfold.clear"), Tester.CLEAR, 0, false);
        add(2, 6, Text.translatable("tester.eightfold.home"), Tester.HOME, 0, true);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 14, 0xFFD4AF37);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
