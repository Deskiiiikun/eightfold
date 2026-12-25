package eightfold;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What the journey gives back: a spider gift per Lord, Echoes to spend, Heat, and boss records. */
public final class Journey {
    public static final int FANG = 0, WEAVER = 1, VOLCANO = 2, STORM = 3, FROST = 4, RIFT = 5, SAND = 6, EMPRESS = 7, NINTH = 8;
    public static final int WEB_HOOK = 6;
    public static final int VIGOR = 0, MIGHT = 1, FORTUNE = 2, MAX_UPGRADE = 5, MAX_HEAT = 3;
    private static final String[] UPGRADES = {"vigor", "might", "fortune"};
    private static final Map<UUID, Long> HOOK = new HashMap<>(), EMBER = new HashMap<>(), VIGOUR = new HashMap<>();

    private Journey() {}

    public static boolean gift(ServerPlayerEntity player, int lord) {
        return (Progress.of(player).defeated & 1 << lord) != 0;
    }

    /** Pulls the player to whatever solid block they are looking at. */
    public static void webHook(ServerPlayerEntity player) {
        long now = player.getWorld().getTime();
        if (!gift(player, FANG) || HOOK.getOrDefault(player.getUuid(), 0L) > now) return;
        HitResult hit = player.raycast(24, 1f, false);
        if (!(hit instanceof BlockHitResult) || hit.getType() != HitResult.Type.BLOCK) return;
        HOOK.put(player.getUuid(), now + 60);
        Vec3d to = hit.getPos().subtract(player.getPos());
        Vec3d pull = to.normalize().multiply(Math.min(2.2, 0.5 + to.length() * 0.08));
        player.setVelocity(pull.x, pull.y + 0.3, pull.z);
        player.velocityModified = true;
        player.fallDistance = 0;
        Vec3d eye = player.getEyePos();
        for (int i = 1; i <= 20; i++) {
            Vec3d p = eye.lerp(hit.getPos(), i / 20.0);
            player.getServerWorld().spawnParticles(ParticleTypes.END_ROD, p.x, p.y - 0.2, p.z, 1, 0, 0, 0, 0);
        }
        player.getServerWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_FISHING_BOBBER_THROW, SoundCategory.PLAYERS, 1f, 0.7f);
    }

    /** Passive gifts; called every tick. */
    public static void tick(ServerPlayerEntity player) {
        long now = player.getWorld().getTime();
        if (gift(player, WEAVER) && player.isSneaking() && !player.isOnGround() && player.getVelocity().y < 0
                && !player.getAbilities().flying) {
            effect(player, StatusEffects.SLOW_FALLING, 5);
        }
        if (now % 20 != 7) return;
        if (gift(player, VOLCANO) && (player.isOnFire() || player.isInLava()) && EMBER.getOrDefault(player.getUuid(), 0L) <= now) {
            EMBER.put(player.getUuid(), now + 1200);
            effect(player, StatusEffects.FIRE_RESISTANCE, 160);
        }
        if (gift(player, STORM) && player.isSprinting()) effect(player, StatusEffects.SPEED, 40);
        if (gift(player, SAND) && player.getHealth() < player.getMaxHealth() * 0.3f && VIGOUR.getOrDefault(player.getUuid(), 0L) <= now) {
            VIGOUR.put(player.getUuid(), now + 900);
            effect(player, StatusEffects.REGENERATION, 120);
        }
        if (gift(player, EMPRESS) && Combat.inOverdrive(player)) {
            effect(player, StatusEffects.STRENGTH, 40);
            effect(player, StatusEffects.NIGHT_VISION, 300);
        }
        if (gift(player, NINTH)) {
            player.removeStatusEffect(StatusEffects.POISON);
            player.removeStatusEffect(StatusEffects.WITHER);
        }
    }

    private static void effect(ServerPlayerEntity player, net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect> type, int ticks) {
        player.addStatusEffect(new StatusEffectInstance(type, ticks, 0, true, false, true));
    }

    public static void addEchoes(ServerPlayerEntity player, int amount) {
        ProgressState.Entry entry = Progress.of(player);
        int gained = amount + amount * entry.upgrades[FORTUNE] / 10;
        entry.echoes += gained;
        Progress.dirty(player);
        player.sendMessage(Text.translatable("message.eightfold.echoes", gained, entry.echoes).formatted(Formatting.AQUA), true);
    }

    /** Records the time, rewards a first flawless win and pays the Heat bonus. */
    public static void bossDown(ServerPlayerEntity player, int lord, int ticks, boolean flawless, int heat) {
        ProgressState.Entry entry = Progress.of(player);
        int seconds = Math.max(1, ticks / 20);
        if (entry.best[lord] == 0 || seconds < entry.best[lord]) {
            entry.best[lord] = seconds;
            player.sendMessage(Text.translatable("message.eightfold.record", seconds / 60, seconds % 60).formatted(Formatting.GOLD), false);
        }
        int echoes = 10 + heat * 5;
        if (flawless && (entry.flawless & 1 << lord) == 0) {
            entry.flawless |= 1 << lord;
            echoes += 20;
            player.sendMessage(Text.translatable("message.eightfold.flawless").formatted(Formatting.LIGHT_PURPLE), false);
        }
        addEchoes(player, echoes);
    }

    private static int price(int rank) {
        return 20 + rank * 20;
    }

    /** The Echo keeper's menu: permanent upgrades, Heat and records. */
    public static void menu(ServerPlayerEntity player) {
        ProgressState.Entry entry = Progress.of(player);
        Dialogue.Menu menu = new Dialogue.Menu(Text.translatable("journey.eightfold.title"),
                Text.translatable("journey.eightfold.body", entry.echoes));
        for (int i = 0; i < UPGRADES.length; i++) {
            int id = i, rank = entry.upgrades[i];
            Text name = Text.translatable("journey.eightfold." + UPGRADES[i], rank, MAX_UPGRADE, price(rank));
            menu.add(name, Items.ECHO_SHARD, () -> {
                if (rank < MAX_UPGRADE && entry.upgrades[id] == rank && entry.echoes >= price(rank)) {
                    entry.echoes -= price(rank);
                    entry.upgrades[id]++;
                    Progress.dirty(player);
                    Progress.refresh(player);
                }
                menu(player);
            });
        }
        if (entry.defeated != 0) {
            menu.add(Text.translatable("journey.eightfold.heat", entry.heat, MAX_HEAT), Items.BLAZE_POWDER, () -> {
                entry.heat = (entry.heat + 1) % (MAX_HEAT + 1);
                Progress.dirty(player);
                menu(player);
            });
        }
        menu.add(Text.translatable("journey.eightfold.records"), Items.CLOCK, () -> {
            for (int i = 0; i < Lords.NAMES.length; i++) {
                if (entry.best[i] == 0) continue;
                player.sendMessage(Text.translatable("journey.eightfold.record_line",
                        Text.translatable("entity.eightfold." + Lords.NAMES[i]), entry.best[i] / 60, entry.best[i] % 60,
                        (entry.flawless & 1 << i) != 0 ? "★" : ""), false);
            }
            menu(player);
        });
        Dialogue.open(player, menu);
    }
}
