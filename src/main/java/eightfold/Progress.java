package eightfold;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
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

    private static void dirty(ServerPlayerEntity player) {
        player.getServer().getOverworld().getPersistentStateManager()
                .getOrCreate(ProgressState.TYPE, "eightfold_progress").markDirty();
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(ProgressPayload.ID, ProgressPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(AllocatePayload.ID, AllocatePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AllocatePayload.ID,
                (payload, context) -> allocate(context.player(), payload.branch()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> refresh(handler.getPlayer()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            refresh(newPlayer);
            if (!alive) newPlayer.setHealth(newPlayer.getMaxHealth());
        });
    }

    public static int pieces(ServerPlayerEntity player, int set) {
        int count = 0;
        for (String id : of(player).gear) {
            if (!id.isEmpty() && Registries.ITEM.get(Identifier.of(id)) instanceof ArtifactItem item && item.set == set) count++;
        }
        return count;
    }

    private static boolean wearing(ServerPlayerEntity player, int slot) {
        return !of(player).gear[slot].isEmpty();
    }

    public static int rank(ServerPlayerEntity player, int branch) {
        return of(player).ranks[branch];
    }

    /** Damage bonus for hits made with the held soul-weapon. */
    public static float damageMultiplier(ServerPlayerEntity player) {
        float bonus = rank(player, VANGUARD) * 0.02f + (wearing(player, 1) ? 0.10f : 0);
        if (player.getMainHandStack().getItem() instanceof SoulWeaponItem weapon) {
            Element element = weapon.element();
            if ((element == Element.POISON || element == Element.SILK) && pieces(player, VENOM) >= 2) bonus += 0.2f;
            if (element == Element.FIRE && pieces(player, VOLCANIC) >= 2) bonus += 0.2f;
            if (element == Element.LIGHTNING && pieces(player, STORM) >= 2) bonus += 0.2f;
            if (element == Element.FROST && pieces(player, FROST) >= 2) bonus += 0.2f;
        }
        if (pieces(player, ECLIPSE) >= 2) bonus += 0.15f;
        return 1 + bonus;
    }

    public static float reactionMultiplier(ServerPlayerEntity player) {
        return 1 + rank(player, ARCANIST) * 0.03f + (pieces(player, SUN) >= 2 ? 0.25f : 0);
    }

    public static float partnerMultiplier(ServerPlayerEntity player) {
        return 1 + rank(player, SYMBIOSIS) * 0.04f + (wearing(player, 3) ? 0.10f : 0)
                + (pieces(player, BOND) >= 2 ? 0.30f : 0);
    }

    public static float critChance(ServerPlayerEntity player) {
        return 0.10f + (wearing(player, 0) ? 0.08f : 0) + (pieces(player, SHADOW) >= 2 ? 0.15f : 0);
    }

    public static int dodgeCooldown(ServerPlayerEntity player) {
        return 50 - rank(player, ACROBAT);
    }

    public static Item equip(ServerPlayerEntity player, ArtifactItem item) {
        ProgressState.Entry entry = of(player);
        String old = entry.gear[item.slot];
        entry.gear[item.slot] = Registries.ITEM.getId(item).toString();
        refresh(player);
        dirty(player);
        player.sendMessage(Text.translatable("message.eightfold.equipped", item.getName()).formatted(Formatting.GOLD), true);
        return old.isEmpty() ? null : Registries.ITEM.get(Identifier.of(old));
    }

    private static void allocate(ServerPlayerEntity player, int branch) {
        ProgressState.Entry entry = of(player);
        if (branch == -1) {
            entry.ranks = new int[5];
        } else {
            int spent = 0;
            for (int r : entry.ranks) spent += r;
            if (branch < 0 || branch > 4 || spent >= entry.level || entry.ranks[branch] >= MAX_RANK) return;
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
        entry.xp += amount;
        while (entry.level < MAX_LEVEL && entry.xp >= needed(entry.level)) {
            entry.xp -= needed(entry.level);
            entry.level++;
            player.sendMessage(Text.translatable("message.eightfold.level", entry.level).formatted(Formatting.GOLD), false);
        }
        dirty(player);
        send(player);
    }

    private static void refresh(ServerPlayerEntity player) {
        EntityAttributeInstance health = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health != null) {
            Identifier id = Eightfold.id("progress_health");
            double bonus = rank(player, BASTION) / 2 + (wearing(player, 2) ? 4 : 0);
            health.removeModifier(id);
            if (bonus > 0) {
                health.addTemporaryModifier(new EntityAttributeModifier(id, bonus, EntityAttributeModifier.Operation.ADD_VALUE));
            }
            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }
        send(player);
    }

    private static void send(ServerPlayerEntity player) {
        ProgressState.Entry e = of(player);
        String ranks = e.ranks[0] + "," + e.ranks[1] + "," + e.ranks[2] + "," + e.ranks[3] + "," + e.ranks[4];
        ServerPlayNetworking.send(player, new ProgressPayload(e.level, e.xp, ranks, String.join(";", e.gear)));
    }
}
