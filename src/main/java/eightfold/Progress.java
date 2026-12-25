package eightfold;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/** Levels, the five skill branches and artifact bonuses. Per-rank numbers are TUNE values. */
public final class Progress {
    public static final int MAX_LEVEL = 50;
    public static final int MAX_RANK = 20;
    public static final int VANGUARD = 0, ARCANIST = 1, ACROBAT = 2, SYMBIOSIS = 3, BASTION = 4;
    public static final int VENOM = 0, VOLCANIC = 1, STORM = 2, FROST = 3, SUN = 4, SHADOW = 5, BOND = 6, ECLIPSE = 7;

    private Progress() {}

    public static ProgressState.Entry of(ServerPlayerEntity player) {
        return player.getServer().getOverworld().getPersistentStateManager()
                .getOrCreate(ProgressState.TYPE, "eightfold_progress").get(player.getUuid());
    }

    public static void dirty(ServerPlayerEntity player) {
        player.getServer().getOverworld().getPersistentStateManager()
                .getOrCreate(ProgressState.TYPE, "eightfold_progress").markDirty();
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(ProgressPayload.ID, ProgressPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(AllocatePayload.ID, AllocatePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AllocatePayload.ID,
                (payload, context) -> allocate(context.player(), payload.branch()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 == 5) server.getPlayerManager().getPlayerList().forEach(Progress::refresh);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> refresh(handler.getPlayer()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            refresh(newPlayer);
            if (!alive) newPlayer.setHealth(newPlayer.getMaxHealth());
        });
    }

    public static final int KEYSTONE_RANK = 12;

    public static int pieces(ServerPlayerEntity player, int set) {
        int count = 0;
        for (ItemStack stack : of(player).gear) {
            if (stack.getItem() instanceof ArtifactItem item && item.set == set) count++;
        }
        return count;
    }

    public static int rank(ServerPlayerEntity player, int branch) {
        return of(player).ranks[branch];
    }

    /** Damage bonus for hits made with the held soul-weapon. */
    public static float damageMultiplier(ServerPlayerEntity player) {
        Stats stats = Stats.of(player);
        float bonus = stats.get(Stat.ATTACK) / 100;
        if (player.getMainHandStack().getItem() instanceof SoulWeaponItem weapon) {
            Element element = weapon.element();
            bonus += stats.get(Stat.ELEMENT) / 100;
            if ((element == Element.POISON || element == Element.SILK) && pieces(player, VENOM) >= 2) bonus += 0.2f;
            if (element == Element.FIRE && pieces(player, VOLCANIC) >= 2) bonus += 0.2f;
            if (element == Element.LIGHTNING && pieces(player, STORM) >= 2) bonus += 0.2f;
            if (element == Element.FROST && pieces(player, FROST) >= 2) bonus += 0.2f;
        }
        if (pieces(player, ECLIPSE) >= 2) bonus += 0.15f;
        if (of(player).keystone(SYMBIOSIS)) bonus -= 0.25f;
        if (AccessoryItem.worn(player, AccessoryItem.GLASS)) bonus += 0.35f;
        bonus += of(player).upgrades[Journey.MIGHT] * 0.03f;
        return Math.max(0.1f, 1 + bonus);
    }

    public static float reactionMultiplier(ServerPlayerEntity player) {
        return 1 + Stats.of(player).get(Stat.MASTERY) / 100 + (pieces(player, SUN) >= 2 ? 0.25f : 0);
    }

    public static float partnerMultiplier(ServerPlayerEntity player) {
        return 1 + Stats.of(player).get(Stat.PARTNER) / 100 + (pieces(player, BOND) >= 2 ? 0.30f : 0);
    }

    public static float critChance(ServerPlayerEntity player) {
        ProgressState.Entry entry = of(player);
        if (entry.keystone(ARCANIST)) return 0;
        for (ItemStack stack : entry.gear) {
            if (stack.getOrDefault(ModItems.CORRUPT, 0) == 3) return 0;
        }
        return Stats.of(player).get(Stat.CRIT) / 100 + (pieces(player, SHADOW) >= 2 ? 0.15f : 0);
    }

    public static float critDamage(ServerPlayerEntity player) {
        return 1 + Stats.of(player).get(Stat.CRIT_DMG) / 100;
    }

    public static int dodgeCooldown(ServerPlayerEntity player) {
        int base = Math.max(12, (int) (50 * (1 - Stats.of(player).get(Stat.DODGE) / 100)));
        return Journey.gift(player, Journey.RIFT) ? base * 3 / 4 : base;
    }

    public static int skillCooldown(ServerPlayerEntity player, int base) {
        return Math.max(10, (int) (base * (1 - Math.min(70, Stats.of(player).get(Stat.COOLDOWN)) / 100)));
    }

    /** Puts the artifact in its slot and hands back whatever was there. */
    public static ItemStack equip(ServerPlayerEntity player, ItemStack stack) {
        int slot;
        if (stack.getItem() instanceof ArtifactItem artifact) slot = artifact.slot;
        else if (stack.getItem() instanceof AccessoryItem accessory) slot = accessory.slot();
        else return ItemStack.EMPTY;
        ProgressState.Entry entry = of(player);
        ItemStack old = entry.gear[slot];
        ItemStack worn = stack.copyWithCount(1);
        if (stack.getItem() instanceof ArtifactItem && !worn.contains(ModItems.STATS)) Rarity.roll(worn, player.getRandom(), 0);
        entry.gear[slot] = worn;
        refresh(player);
        dirty(player);
        player.sendMessage(Text.translatable("message.eightfold.equipped", stack.getName()).formatted(Formatting.GOLD), true);
        return old;
    }

    /** A click on a worn-gear slot: swap it with whatever the cursor carries, like a real slot. */
    private static void clickSlot(ServerPlayerEntity player, int slot) {
        ProgressState.Entry entry = of(player);
        if (slot < 0 || slot >= entry.gear.length || player.currentScreenHandler != player.playerScreenHandler) return;
        ItemStack cursor = player.currentScreenHandler.getCursorStack();
        ItemStack worn = entry.gear[slot];
        if (cursor.isEmpty()) {
            if (worn.isEmpty()) return;
            entry.gear[slot] = ItemStack.EMPTY;
            player.currentScreenHandler.setCursorStack(worn);
        } else {
            boolean fits = cursor.getItem() instanceof ArtifactItem artifact && artifact.slot == slot
                    || cursor.getItem() instanceof AccessoryItem accessory && accessory.slot() == slot;
            if (!fits || cursor.getCount() != 1) return;
            ItemStack next = cursor.copy();
            if (next.getItem() instanceof ArtifactItem && !next.contains(ModItems.STATS)) Rarity.roll(next, player.getRandom(), 0);
            entry.gear[slot] = next;
            player.currentScreenHandler.setCursorStack(worn);
        }
        player.currentScreenHandler.sendContentUpdates();
        refresh(player);
        dirty(player);
    }

    public static void unequip(ServerPlayerEntity player, int slot) {
        ProgressState.Entry entry = of(player);
        if (slot < 0 || slot >= entry.gear.length || entry.gear[slot].isEmpty()) return;
        player.getInventory().offerOrDrop(entry.gear[slot]);
        entry.gear[slot] = ItemStack.EMPTY;
        refresh(player);
        dirty(player);
    }

    public static void defeated(ServerPlayerEntity player, int lord) {
        ProgressState.Entry entry = of(player);
        int stage = entry.partnerStage();
        if ((entry.defeated & 1 << lord) == 0) {
            player.sendMessage(Text.translatable("gift.eightfold." + lord).formatted(Formatting.GREEN, Formatting.BOLD), false);
        }
        entry.defeated |= 1 << lord;
        if (entry.partnerStage() > stage) {
            player.sendMessage(Text.translatable("message.eightfold.evolved",
                    Text.translatable("partner.eightfold.stage" + entry.partnerStage())).formatted(Formatting.AQUA, Formatting.BOLD), false);
        }
        dirty(player);
        refresh(player);
    }

    /** 0..4 buys a rank, -1 respecs, 10..14 toggles a keystone, 20..25 takes an artifact off. */
    private static void allocate(ServerPlayerEntity player, int branch) {
        ProgressState.Entry entry = of(player);
        if (branch >= 30) {
            clickSlot(player, branch - 30);
            return;
        }
        if (branch >= 20) {
            unequip(player, branch - 20);
            return;
        }
        if (branch >= 10) {
            int b = branch - 10;
            if (b > 4 || entry.ranks[b] < KEYSTONE_RANK) return;
            if ((entry.keystones & 1 << b) == 0 && Integer.bitCount(entry.keystones) >= 2) return;
            entry.keystones ^= 1 << b;
        } else if (branch == -1) {
            entry.ranks = new int[5];
            entry.keystones = 0;
        } else {
            int spent = 0;
            for (int r : entry.ranks) spent += r;
            if (branch < 0 || spent >= entry.level || entry.ranks[branch] >= MAX_RANK) return;
            entry.ranks[branch]++;
        }
        refresh(player);
        dirty(player);
    }

    public static int needed(int level) {
        return 50 + level * 10;
    }

    public static void addXp(ServerPlayerEntity player, int amount) {
        ProgressState.Entry entry = of(player);
        if (entry.level >= MAX_LEVEL) return;
        entry.xp += (int) (amount * (1 + Stats.of(player).get(Stat.XP) / 100));
        while (entry.level < MAX_LEVEL && entry.xp >= needed(entry.level)) {
            entry.xp -= needed(entry.level);
            entry.level++;
            player.sendMessage(Text.translatable("message.eightfold.level", entry.level).formatted(Formatting.GOLD), false);
        }
        dirty(player);
        send(player);
    }

    private static void modifier(ServerPlayerEntity player, net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.attribute.EntityAttribute> attribute,
                                 double value, EntityAttributeModifier.Operation operation) {
        EntityAttributeInstance instance = player.getAttributeInstance(attribute);
        if (instance == null) return;
        Identifier id = Eightfold.id("progress");
        EntityAttributeModifier current = instance.getModifier(id);
        if (current != null && current.value() == value) return;
        instance.removeModifier(id);
        if (value != 0) instance.addTemporaryModifier(new EntityAttributeModifier(id, value, operation));
    }

    /** Re-applies attribute bonuses; also run every second so armour and keystones stay current. */
    public static void refresh(ServerPlayerEntity player) {
        Stats stats = Stats.of(player);
        modifier(player, EntityAttributes.GENERIC_MAX_HEALTH, Math.floor(stats.get(Stat.HEALTH)) - (AccessoryItem.worn(player, AccessoryItem.GLASS) ? 6 : 0)
                + of(player).upgrades[Journey.VIGOR] * 2 - (Halls.boon(player, Halls.FRAIL) ? 4 : 0), EntityAttributeModifier.Operation.ADD_VALUE);
        modifier(player, EntityAttributes.GENERIC_ARMOR_TOUGHNESS, stats.get(Stat.TOUGHNESS), EntityAttributeModifier.Operation.ADD_VALUE);
        modifier(player, EntityAttributes.GENERIC_MOVEMENT_SPEED, stats.get(Stat.SPEED) / 100, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modifier(player, EntityAttributes.GENERIC_ATTACK_SPEED, stats.get(Stat.ATK_SPEED) / 100, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        send(player);
    }

    private static void send(ServerPlayerEntity player) {
        ProgressState.Entry e = of(player);
        String numbers = e.level + "," + e.xp + "," + e.ranks[0] + "," + e.ranks[1] + "," + e.ranks[2] + ","
                + e.ranks[3] + "," + e.ranks[4] + "," + e.keystones + "," + e.defeated;
        ServerPlayNetworking.send(player, new ProgressPayload(numbers, java.util.List.of(e.gear), Stats.of(player).lines()));
    }
}
