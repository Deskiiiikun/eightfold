package eightfold.client;

import eightfold.ArmorSets;
import eightfold.ArtifactItem;
import eightfold.Tester;
import eightfold.TesterPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Everything a tester needs, in four columns of ordinary Minecraft buttons. */
public class TesterScreen extends Screen {
    private static final String[] BOSSES = {"forest_fang", "sky_weaver", "volcano_crusher", "storm_runner",
            "frost_queen", "rift_hunter", "sand_pharaoh", "eclipse_empress", "hollow_scorpion"};
    private static final int BW = 102, STEP = 106;

    public TesterScreen() {
        super(Text.translatable("screen.eightfold.tester"));
    }

    private void add(int column, int row, Text label, int action, int arg, boolean close) {
        addDrawableChild(ButtonWidget.builder(label, button -> {
            ClientPlayNetworking.send(new TesterPayload(action, arg));
            if (close) close();
        }).dimensions(width / 2 - STEP * 2 + 2 + column * STEP, 24 + row * 19, BW, 18).build());
    }

    private static Text t(String key, Object... args) {
        return Text.translatable("tester.eightfold." + key, args);
    }

    @Override
    protected void init() {
        for (int i = 0; i < BOSSES.length; i++) {
            add(0, i, Text.translatable("entity.eightfold." + BOSSES[i]), Tester.ARENA, i, true);
        }
        for (int i = 0; i < ArtifactItem.SETS.length; i++) {
            add(1, i, Text.translatable("set.eightfold." + ArtifactItem.SETS[i]), Tester.ARTIFACT_SET, i, false);
        }
        for (int i = 0; i < ArmorSets.SETS.length; i++) {
            add(2, i, Text.translatable("armorset.eightfold." + ArmorSets.SETS[i]), Tester.ARMOR, i, false);
        }
        int row = 0;
        add(3, row++, t("weapons", 1), Tester.WEAPONS, 1, false);
        add(3, row++, t("weapons", 5), Tester.WEAPONS, 5, false);
        add(3, row++, t("items"), Tester.ITEMS, 0, false);
        add(3, row++, t("materials"), Tester.MATERIALS, 0, false);
        add(3, row++, t("level"), Tester.MAX_LEVEL, 0, false);
        add(3, row++, t("evolve"), Tester.EVOLVE, 0, false);
        add(3, row++, t("spire"), Tester.SITE, 0, true);
        add(3, row++, t("shrine"), Tester.SITE, 1, true);
        add(3, row++, t("territory"), Tester.SITE, 3, true);
        add(3, row++, t("halls"), Tester.HALLS, 0, true);
        add(3, row++, t("sanctuary"), Tester.SANCTUARY, 0, true);
        add(3, row++, t("home"), Tester.HOME, 0, true);
        add(3, row, t("clear"), Tester.CLEAR, 0, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 9, 0xFFD4AF37);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
