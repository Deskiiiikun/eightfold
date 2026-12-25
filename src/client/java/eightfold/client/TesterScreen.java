package eightfold.client;

import eightfold.ArmorSets;
import eightfold.ArtifactItem;
import eightfold.ModItems;
import eightfold.Tester;
import eightfold.TesterPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** The tester's menu, shaped like the creative inventory: tabs across the top, one icon per action. */
public class TesterScreen extends Screen {
    private record Entry(Item icon, Text name, int action, int arg, boolean close) {}

    private static final String[] BOSSES = {"forest_fang", "sky_weaver", "volcano_crusher", "storm_runner",
            "frost_queen", "rift_hunter", "sand_pharaoh", "eclipse_empress", "hollow_scorpion"};
    private static final String[] TABS = {"bosses", "artifacts", "armor", "tools", "world"};
    private static final int W = 176, H = 90;
    private static int tab;

    public TesterScreen() {
        super(Text.translatable("screen.eightfold.tester"));
    }

    private static Text t(String key, Object... args) {
        return Text.translatable("tester.eightfold." + key, args);
    }

    private static List<Entry> entries(int tab) {
        List<Entry> list = new ArrayList<>();
        switch (tab) {
            case 0 -> {
                for (int i = 0; i < BOSSES.length; i++) {
                    list.add(new Entry(ModItems.TROPHIES.get(i), Text.translatable("entity.eightfold." + BOSSES[i]), Tester.ARENA, i, true));
                }
            }
            case 1 -> {
                for (int i = 0; i < ArtifactItem.SETS.length; i++) {
                    list.add(new Entry(ModItems.ARTIFACTS.get(i * 4), Text.translatable("set.eightfold." + ArtifactItem.SETS[i]),
                            Tester.ARTIFACT_SET, i, false));
                }
            }
            case 2 -> {
                for (int i = 0; i < ArmorSets.SETS.length; i++) {
                    list.add(new Entry(ArmorSets.ITEMS.get(i * 4 + 1), Text.translatable("armorset.eightfold." + ArmorSets.SETS[i]),
                            Tester.ARMOR, i, false));
                }
            }
            case 3 -> {
                list.add(new Entry(ModItems.WEAPONS.get(0), t("weapons", 1), Tester.WEAPONS, 1, false));
                list.add(new Entry(ModItems.WEAPONS.get(3), t("weapons", 5), Tester.WEAPONS, 5, false));
                list.add(new Entry(ModItems.ACCESSORIES.get(0), t("items"), Tester.ITEMS, 0, false));
                list.add(new Entry(ModItems.SILK_ECHO, t("materials"), Tester.MATERIALS, 0, false));
                list.add(new Entry(Items.EXPERIENCE_BOTTLE, t("level"), Tester.MAX_LEVEL, 0, false));
                list.add(new Entry(Items.SPIDER_EYE, t("evolve"), Tester.EVOLVE, 0, false));
                list.add(new Entry(Items.BARRIER, t("clear"), Tester.CLEAR, 0, false));
            }
            default -> {
                list.add(new Entry(Items.COBWEB, t("spire"), Tester.SITE, 0, true));
                list.add(new Entry(Items.BELL, t("shrine"), Tester.SITE, 1, true));
                list.add(new Entry(Items.GRASS_BLOCK, t("territory"), Tester.SITE, 3, true));
                list.add(new Entry(Items.ENDER_EYE, t("halls"), Tester.HALLS, 0, true));
                list.add(new Entry(Items.LANTERN, t("sanctuary"), Tester.SANCTUARY, 0, true));
                list.add(new Entry(Items.RED_BED, t("home"), Tester.HOME, 0, true));
            }
        }
        return list;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        for (int i = 0; i < TABS.length; i++) Ui.panel(context, left() + i * 28, top() - 24, 28, i == tab ? 32 : 28);
        Ui.panel(context, left(), top(), W, H);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        Item[] icons = {ModItems.TROPHIES.get(0), ModItems.ARTIFACTS.get(0), ArmorSets.ITEMS.get(1), Items.COMMAND_BLOCK, Items.FILLED_MAP};
        List<Text> tooltip = null;
        for (int i = 0; i < TABS.length; i++) {
            context.drawItem(new ItemStack(icons[i]), left() + i * 28 + 6, top() - 18);
            if (Ui.over(mouseX, mouseY, left() + i * 28, top() - 24, 28, 24)) tooltip = List.of(t("tab." + TABS[i]));
        }
        context.drawText(textRenderer, t("tab." + TABS[tab]), left() + 8, top() + 8, Ui.TEXT, false);
        List<Entry> list = entries(tab);
        for (int i = 0; i < 27; i++) {
            int sx = left() + 7 + i % 9 * 18, sy = top() + 22 + i / 9 * 18;
            boolean over = i < list.size() && Ui.over(mouseX, mouseY, sx, sy, 18, 18);
            Ui.slot(context, sx, sy, over);
            if (i < list.size()) context.drawItem(new ItemStack(list.get(i).icon()), sx + 1, sy + 1);
            if (over) tooltip = List.of(list.get(i).name());
        }
        if (tooltip != null) context.drawTooltip(textRenderer, tooltip, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < TABS.length; i++) {
            if (Ui.over(mouseX, mouseY, left() + i * 28, top() - 24, 28, 24)) {
                tab = i;
                return true;
            }
        }
        List<Entry> list = entries(tab);
        for (int i = 0; i < list.size(); i++) {
            if (!Ui.over(mouseX, mouseY, left() + 7 + i % 9 * 18, top() + 22 + i / 9 * 18, 18, 18)) continue;
            Entry entry = list.get(i);
            ClientPlayNetworking.send(new TesterPayload(entry.action(), entry.arg()));
            client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(
                    net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1f));
            if (entry.close()) close();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
