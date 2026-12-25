package eightfold;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;

import java.util.Optional;

/** What each keeper of the Haven offers. */
public final class Npcs {
    public static final int BOUNTY = 12;
    /** echoes, extra item, extra count, awakening cores; per tier reached */
    private static final int[] ECHO_COST = {6, 12, 20, 32, 48};
    private static final int[] CORE_COST = {0, 1, 1, 2, 2};
    private static final Item[] MATERIAL = {Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.BLAZE_ROD, Items.NETHERITE_INGOT};
    private static final int[] MATERIAL_COUNT = {8, 4, 4, 4, 1};

    private Npcs() {}

    public static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                server.execute(() -> welcome(handler.getPlayer())));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof SpiderEntity && !(entity instanceof LordEntity)
                    && source.getAttacker() instanceof ServerPlayerEntity player) {
                Progress.of(player).bountyProgress++;
                Progress.dirty(player);
            }
        });
    }

    /** First time in a world: arrive at the Haven. */
    private static void welcome(ServerPlayerEntity player) {
        ProgressState.Entry entry = Progress.of(player);
        if (entry.welcomed) return;
        entry.welcomed = true;
        Progress.dirty(player);
        BlockPos haven = WorldDirector.haven(player.getServer());
        player.teleport(player.getServer().getOverworld(), haven.getX() + 0.5, haven.getY() + 1, haven.getZ() + 8.5, 180, 0);
        player.setSpawnPoint(World.OVERWORLD, haven.add(0, 1, 8), 180, true, false);
        player.networkHandler.sendPacket(new TitleS2CPacket(Text.translatable("title.eightfold.welcome").formatted(Formatting.GOLD)));
        player.networkHandler.sendPacket(new SubtitleS2CPacket(Text.translatable("title.eightfold.welcome.sub").formatted(Formatting.AQUA)));
    }

    private static Text tr(String key, Object... args) {
        return Text.translatable("npc.eightfold." + key, args);
    }

    private static Dialogue.Menu menu(int role) {
        String name = HavenNpcEntity.ROLES[role];
        return new Dialogue.Menu(tr(name), tr(name + ".line"));
    }

    public static void talk(ServerPlayerEntity player, int role) {
        switch (role) {
            case 0 -> orin(player);
            case 1 -> kael(player);
            case 2 -> mira(player);
            case 3 -> talia(player);
            default -> vex(player);
        }
    }

    private static void sound(ServerPlayerEntity player, net.minecraft.sound.SoundEvent event, float pitch) {
        player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundCategory.NEUTRAL, 1f, pitch);
    }

    private static void fail(ServerPlayerEntity player, Text text) {
        player.sendMessage(text.copy().formatted(Formatting.RED), true);
        sound(player, SoundEvents.ENTITY_VILLAGER_NO, 1f);
    }

    /** Takes all the listed costs, or none. Creative pays nothing. */
    private static boolean pay(ServerPlayerEntity player, Object... costs) {
        if (player.isCreative()) return true;
        for (int i = 0; i < costs.length; i += 2) {
            Item item = (Item) costs[i];
            int need = (Integer) costs[i + 1];
            if (player.getInventory().count(item) < need) {
                fail(player, tr("cannot_pay", need, item.getName()));
                return false;
            }
        }
        for (int i = 0; i < costs.length; i += 2) {
            Item item = (Item) costs[i];
            int need = (Integer) costs[i + 1];
            for (int s = 0; s < player.getInventory().size() && need > 0; s++) {
                ItemStack stack = player.getInventory().getStack(s);
                if (!stack.isOf(item)) continue;
                int take = Math.min(need, stack.getCount());
                stack.decrement(take);
                need -= take;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ Elder Orin

    private static void orin(ServerPlayerEntity player) {
        ProgressState.Entry entry = Progress.of(player);
        Dialogue.Menu menu = menu(0);
        if (!entry.starter) {
            menu.add(tr("orin.starter"), ModItems.DORMANT_MANACLE, () -> starter(player));
        }
        menu.add(tr("orin.compass"), Items.COMPASS, () -> compass(player));
        menu.add(Text.translatable("journey.eightfold.title"), Items.ECHO_SHARD, () -> Journey.menu(player));
        menu.add(tr("orin.bounty", Math.min(entry.bountyProgress, BOUNTY), BOUNTY), Items.SPIDER_EYE, () -> {
            if (entry.bountyProgress < BOUNTY) {
                fail(player, tr("orin.bounty_more", BOUNTY - entry.bountyProgress));
            } else {
                entry.bountyProgress = 0;
                player.getInventory().offerOrDrop(new ItemStack(ModItems.SILK_ECHO, 14));
                player.getInventory().offerOrDrop(new ItemStack(ModItems.ARTIFACT_DUST, 6));
                Progress.addXp(player, 200);
                sound(player, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.2f);
            }
            orin(player);
        });
        menu.add(tr("orin.path", entry.lordsDown(), Lords.NAMES.length), Items.BOOK, () -> {
            for (int i = 0; i < Lords.NAMES.length; i++) {
                boolean done = (entry.defeated & 1 << i) != 0;
                player.sendMessage(Text.literal(done ? "\u2714 " : "\u25c7 ").append(Text.translatable("entity.eightfold." + Lords.NAMES[i]))
                        .formatted(done ? Formatting.GREEN : Formatting.GRAY), false);
            }
        });
        Dialogue.open(player, menu);
    }

    private static void starter(ServerPlayerEntity player) {
        Dialogue.Menu menu = new Dialogue.Menu(tr("orin"), tr("orin.choose"));
        for (Item weapon : ModItems.WEAPONS) {
            menu.add(weapon.getName(), weapon, () -> {
                ProgressState.Entry entry = Progress.of(player);
                if (entry.starter) return;
                entry.starter = true;
                Progress.dirty(player);
                player.getInventory().offerOrDrop(new ItemStack(weapon));
                player.getInventory().offerOrDrop(new ItemStack(ModItems.DORMANT_MANACLE));
                player.getInventory().offerOrDrop(new ItemStack(ModItems.COMBAT_FLASK));
                player.getInventory().offerOrDrop(new ItemStack(Items.BREAD, 16));
                sound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.2f);
            });
        }
        Dialogue.open(player, menu);
    }

    private static void compass(ServerPlayerEntity player) {
        ProgressState.Entry entry = Progress.of(player);
        for (int lord = 0; lord < Lords.EMPRESS; lord++) {
            if ((entry.defeated & 1 << lord) != 0) continue;
            BlockPos at = WorldDirector.territoryColumn(player.getServer().getOverworld(), lord).withY(64);
            ItemStack compass = new ItemStack(Items.COMPASS);
            compass.set(DataComponentTypes.LODESTONE_TRACKER,
                    new LodestoneTrackerComponent(Optional.of(GlobalPos.create(World.OVERWORLD, at)), false));
            compass.set(DataComponentTypes.CUSTOM_NAME, tr("orin.compass_to",
                    Text.translatable("entity.eightfold." + Lords.NAMES[lord])).copy().formatted(Formatting.GOLD));
            player.getInventory().offerOrDrop(compass);
            // the first key is Orin's gift; each Lord carries the next one
            if (lord == 0 && player.getInventory().count(ModItems.FANG_KEY) == 0) {
                player.getInventory().offerOrDrop(new ItemStack(ModItems.FANG_KEY));
            }
            player.sendMessage(tr("orin.coords", at.getX(), at.getZ()).copy().formatted(Formatting.YELLOW), false);
            return;
        }
        player.sendMessage(tr("orin.all_done"), false);
    }

    // ------------------------------------------------------------------ Kael the Forge Master

    private static void kael(ServerPlayerEntity player) {
        ItemStack held = player.getMainHandStack();
        Dialogue.Menu menu = menu(1);
        if (held.getItem() instanceof SoulWeaponItem weapon) {
            int tier = SoulWeaponItem.tier(held);
            if (tier < SoulWeaponItem.MAX_TIER) {
                menu.add(tr("kael.evolve", tier + 1, ECHO_COST[tier], CORE_COST[tier], MATERIAL_COUNT[tier], MATERIAL[tier].getName()),
                        held.copy(), () -> {
                            if (player.getMainHandStack() != held || SoulWeaponItem.tier(held) != tier) return;
                            if (pay(player, ModItems.SILK_ECHO, ECHO_COST[tier], ModItems.AWAKENING_CORE, CORE_COST[tier],
                                    MATERIAL[tier], MATERIAL_COUNT[tier])) {
                                held.set(ModItems.TIER, tier + 1);
                                sound(player, SoundEvents.BLOCK_ANVIL_USE, 1.3f);
                                Fx.helix(player.getServerWorld(), player.getPos(), weapon.element());
                            }
                            kael(player);
                        });
            }
            if (tier >= 3) {
                String kind = weapon.kindName();
                for (int aspect = 1; aspect <= 2; aspect++) {
                    int chosen = aspect;
                    menu.add(tr("kael.aspect", Text.translatable("aspect.eightfold." + kind + aspect)), Items.NETHER_STAR, () -> {
                        held.set(ModItems.ASPECT, chosen);
                        sound(player, SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.2f);
                        kael(player);
                    });
                }
            }
        }
        if (Rarity.applies(held)) {
            menu.add(tr("kael.reforge", 75), Items.ANVIL, () -> {
                if (player.getMainHandStack() == held && pay(player, ModItems.SILK_ECHO, 75)) {
                    Rarity.roll(held, player.getRandom(), 0);
                    sound(player, SoundEvents.BLOCK_SMITHING_TABLE_USE, 1f);
                    player.sendMessage(Text.translatable("rarity.eightfold." + Rarity.NAMES[Rarity.of(held)]).formatted(Formatting.GOLD), true);
                }
                kael(player);
            });
        }
        menu.add(tr("kael.armor"), Items.IRON_CHESTPLATE, () -> armory(player));
        Dialogue.open(player, menu);
    }

    private static void armory(ServerPlayerEntity player) {
        int defeated = Progress.of(player).defeated;
        Dialogue.Menu menu = new Dialogue.Menu(tr("kael"), tr("kael.armor_line", 24));
        for (int set = 0; set < ArmorSets.SETS.length; set++) {
            int lord = ArmorSets.UNLOCK[set];
            if (lord >= 0 && !player.isCreative() && (defeated & 1 << lord) == 0) continue;
            int s = set;
            menu.add(Text.translatable("armorset.eightfold." + ArmorSets.SETS[set]), ArmorSets.ITEMS.get(set * 4 + 1), () -> {
                Dialogue.Menu pieces = new Dialogue.Menu(tr("kael"), tr("kael.armor_line", 24));
                for (int p = 0; p < 4; p++) {
                    Item item = ArmorSets.ITEMS.get(s * 4 + p);
                    pieces.add(item.getName(), item, () -> {
                        if (pay(player, ModItems.SILK_ECHO, 24)) {
                            player.getInventory().offerOrDrop(Rarity.roll(new ItemStack(item), player.getRandom(), 0));
                            sound(player, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE.value(), 1f);
                        }
                        armory(player);
                    });
                }
                Dialogue.open(player, pieces);
            });
        }
        Dialogue.open(player, menu);
    }

    // ------------------------------------------------------------------ Mira the Relic Weaver

    private static void mira(ServerPlayerEntity player) {
        ProgressState.Entry entry = Progress.of(player);
        Dialogue.Menu menu = menu(2);
        for (ItemStack artifact : entry.gear) {
            if (artifact.isEmpty()) continue;
            int level = artifact.getOrDefault(ModItems.LEVEL, 0);
            if (level >= 12) continue;
            int cost = 2 + level;
            menu.add(tr("mira.upgrade", artifact.getItem().getName(), level + 1, cost), artifact.copy(), () -> {
                if (artifact.getOrDefault(ModItems.LEVEL, 0) == level && pay(player, ModItems.SILK_ECHO, cost, ModItems.ARTIFACT_DUST, 1)) {
                    Rarity.upgrade(artifact, player.getRandom());
                    Progress.dirty(player);
                    Progress.refresh(player);
                    sound(player, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, 1.3f);
                }
                mira(player);
            });
        }
        menu.add(tr("mira.stance"), Items.COBWEB, () -> Abilities.partnerMenu(player));
        menu.add(tr("mira.respec"), Items.EXPERIENCE_BOTTLE, () -> {
            entry.ranks = new int[5];
            entry.keystones = 0;
            Progress.dirty(player);
            Progress.refresh(player);
            sound(player, SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.4f);
        });
        Dialogue.open(player, menu);
    }

    // ------------------------------------------------------------------ Talia the Alchemist

    private static void talia(ServerPlayerEntity player) {
        Dialogue.Menu menu = menu(3);
        menu.add(tr("talia.flask", 8), ModItems.COMBAT_FLASK, () -> {
            if (pay(player, ModItems.SILK_ECHO, 8)) player.getInventory().offerOrDrop(new ItemStack(ModItems.COMBAT_FLASK));
            talia(player);
        });
        menu.add(tr("talia.refill"), Items.GOLD_NUGGET, () -> {
            for (int s = 0; s < player.getInventory().size(); s++) {
                ItemStack stack = player.getInventory().getStack(s);
                while (stack.isOf(ModItems.COMBAT_FLASK) && FlaskItem.charges(stack) < FlaskItem.max(player)
                        && pay(player, Items.GOLD_NUGGET, 1)) {
                    FlaskItem.refill(stack, player);
                    sound(player, SoundEvents.ITEM_BOTTLE_FILL, 1.2f);
                }
            }
            talia(player);
        });
        menu.add(tr("talia.heart"), ModItems.HEART_CRYSTAL, () -> {
            if (pay(player, ModItems.HEART_SHARD, 4)) player.getInventory().offerOrDrop(new ItemStack(ModItems.HEART_CRYSTAL));
            talia(player);
        });
        menu.add(tr("talia.food", 4), Items.GOLDEN_CARROT, () -> {
            if (pay(player, ModItems.SILK_ECHO, 4)) player.getInventory().offerOrDrop(new ItemStack(Items.GOLDEN_CARROT, 8));
            talia(player);
        });
        Dialogue.open(player, menu);
    }

    // ------------------------------------------------------------------ Vex the Rift Runner

    private static void vex(ServerPlayerEntity player) {
        Dialogue.Menu menu = menu(4);
        menu.add(tr("vex.halls"), Items.ENDER_PEARL, () -> Halls.enter(player));
        menu.add(tr("vex.sanctuary"), ModItems.ECLIPSE_KEY, () -> {
            if (!player.isCreative() && (Progress.of(player).defeated & 0x7F) != 0x7F) {
                fail(player, tr("vex.locked"));
            } else {
                Halls.sanctuary(player);
            }
        });
        Dialogue.open(player, menu);
    }
}
