package eightfold;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server side of dodge-dash, elemental marks, reactions and the Sync gauge. */
public final class Combat {
    private static final int MARK_TICKS = 200;
    private static final int IFRAME_TICKS = 8;
    private static final int OVERDRIVE_TICKS = 240;

    private record Mark(Element element, long expires) {}

    private static final Map<UUID, Mark> MARKS = new HashMap<>();
    private static final Map<UUID, Long> IFRAMES = new HashMap<>();
    private static final Map<UUID, Long> NEXT_DODGE = new HashMap<>();
    private static final Map<UUID, Integer> SYNC = new HashMap<>();
    private static final Map<UUID, Long> OVERDRIVE = new HashMap<>();
    private static final Map<UUID, Integer> KILLS = new HashMap<>();
    private static final Map<UUID, Long> THORNS = new HashMap<>();
    private static final Map<UUID, Long> ROOTS = new HashMap<>(), PHOENIX = new HashMap<>();
    private static final java.util.Set<UUID> SURE_CRIT = new java.util.HashSet<>();

    private Combat() {}

    public static void init() {
        PayloadTypeRegistry.playC2S().register(DodgePayload.ID, DodgePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(StatusPayload.ID, StatusPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ShakePayload.ID, ShakePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DodgePayload.ID,
                (payload, context) -> dodge(context.player(), payload.x(), payload.z()));

        ModBlocks.init();
        Trials.init();
        SilkMoon.init();
        WorldDirector.init();
        Dialogue.init();
        Npcs.init();
        Halls.init();
        DamageNumbers.init();
        Abilities.init();

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            long now = entity.getWorld().getTime();
            if (IFRAMES.getOrDefault(entity.getUuid(), 0L) > now) return false;
            // Wind Walker keystone
            if (entity instanceof ServerPlayerEntity walker && source.isIn(net.minecraft.registry.tag.DamageTypeTags.IS_FALL)
                    && Progress.of(walker).keystone(Progress.ACROBAT)) return false;
            // Volcanic Core: being hit erupts a fire ring (once every 2 seconds)
            if (entity instanceof ServerPlayerEntity player && source.getAttacker() != null
                    && Progress.pieces(player, Progress.VOLCANIC) >= 4
                    && THORNS.getOrDefault(player.getUuid(), 0L) <= now) {
                THORNS.put(player.getUuid(), now + 40);
                for (LivingEntity target : targetsAround(player, 4)) target.setOnFireFor(4);
                player.getServerWorld().spawnParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.5,
                        player.getZ(), 40, 1.5, 0.2, 1.5, 0.05);
            }
            // Thorn Warden: whoever strikes you is rooted
            if (entity instanceof ServerPlayerEntity player && source.getAttacker() != null
                    && ArmorSets.pieces(player, ArmorSets.THORNWARDEN) >= 4
                    && ROOTS.getOrDefault(player.getUuid(), 0L) <= now) {
                ROOTS.put(player.getUuid(), now + 100);
                for (LivingEntity target : targetsAround(player, 4)) {
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 6));
                }
                player.getServerWorld().spawnParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 0.3,
                        player.getZ(), 40, 2, 0.2, 2, 0);
            }
            return true;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity player) || !AccessoryItem.worn(player, AccessoryItem.PHOENIX)) return true;
            long now = player.getWorld().getTime();
            if (PHOENIX.getOrDefault(player.getUuid(), 0L) > now) return true;
            PHOENIX.put(player.getUuid(), now + 6000);
            player.setHealth(player.getMaxHealth() * 0.3f);
            IFRAMES.put(player.getUuid(), now + 40);
            player.getServerWorld().spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1,
                    player.getZ(), 60, 0.5, 0.8, 0.5, 0.3);
            return false;
        });

        HeartCrystalItem.init();
        Progress.init();
        SetEffects.init();
        HandEffects.init();
        Tester.init();

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof HostileEntity && source.getAttacker() instanceof ServerPlayerEntity player) {
                Progress.addXp(player, entity instanceof LordEntity ? 200 : 10);
            }
        });

        // every fifth monster kill refills one flask charge
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof HostileEntity) || !(source.getAttacker() instanceof ServerPlayerEntity player)) return;
            if (KILLS.merge(player.getUuid(), 1, Integer::sum) < (Progress.of(player).keystone(Progress.BASTION) ? 3 : 5)) return;
            KILLS.remove(player.getUuid());
            for (ItemStack stack : player.getInventory().main) {
                if (stack.isOf(ModItems.COMBAT_FLASK) && FlaskItem.charges(stack) < FlaskItem.max(player)) {
                    FlaskItem.refill(stack, player);
                    break;
                }
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            MARKS.remove(entity.getUuid());
            if (entity instanceof SpiderEntity && !(entity instanceof LordEntity)
                    && source.getAttacker() instanceof ServerPlayerEntity
                    && entity.getRandom().nextFloat() < 0.6f) {
                entity.dropStack(new ItemStack(ModItems.SILK_ECHO));
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            MARKS.clear();
            IFRAMES.clear();
            NEXT_DODGE.clear();
            SYNC.clear();
            OVERDRIVE.clear();
            KILLS.clear();
            THORNS.clear();
            SURE_CRIT.clear();
            HITS.clear();
            SetEffects.clear();
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 600 == 0) {
                long now = server.getOverworld().getTime();
                MARKS.values().removeIf(m -> m.expires() < now);
            }
        });
    }

    private static void dodge(ServerPlayerEntity player, float x, float z) {
        long now = player.getWorld().getTime();
        if (player.isSpectator() || player.hasVehicle() || NEXT_DODGE.getOrDefault(player.getUuid(), 0L) > now) return;
        if (!Float.isFinite(x) || !Float.isFinite(z)) return;
        Vec3d dir = new Vec3d(x, 0, z);
        if (dir.lengthSquared() < 0.01) dir = player.getRotationVector().multiply(1, 0, 1);
        if (dir.lengthSquared() < 0.01) return;
        dir = dir.normalize().multiply(1.25); // about 4 blocks
        player.setVelocity(dir.x, player.isOnGround() ? 0.15 : player.getVelocity().y, dir.z);
        player.velocityModified = true;
        NEXT_DODGE.put(player.getUuid(), now + Progress.dodgeCooldown(player));
        if (Progress.pieces(player, Progress.SHADOW) >= 4) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 40));
            SURE_CRIT.add(player.getUuid());
        }
        if (ArmorSets.pieces(player, ArmorSets.SHADOWWRAP) >= 4) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 40));
            AMBUSH.add(player.getUuid());
        }
        IFRAMES.put(player.getUuid(), now + IFRAME_TICKS);
        Abilities.onDodge(player);
        sync(player);
        ServerWorld world = player.getServerWorld();
        world.spawnParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.8, player.getZ(), 14, 0.3, 0.4, 0.3, 0.02);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.7f, 1.6f);
    }

    public static void endOverdrive(ServerPlayerEntity player) {
        OVERDRIVE.remove(player.getUuid());
        player.removeStatusEffect(StatusEffects.GLOWING);
        sync(player);
    }

    public static boolean isValidTarget(LivingEntity target) {
        return target.isAlive() && (target instanceof HostileEntity);
    }

    public static List<LivingEntity> targetsAround(LivingEntity center, double radius) {
        return center.getWorld().getEntitiesByClass(LivingEntity.class,
                center.getBoundingBox().expand(radius), e -> e != center && isValidTarget(e));
    }

    public static boolean inOverdrive(ServerPlayerEntity player) {
        return OVERDRIVE.getOrDefault(player.getUuid(), 0L) > player.getWorld().getTime();
    }

    /** Deals a hit from the player, ignoring the usual hurt cooldown so follow-ups land. */
    public static void hit(ServerPlayerEntity player, LivingEntity target, float amount) {
        target.timeUntilRegen = 0;
        float dealt = amount * Progress.damageMultiplier(player) * aspectBonus(player) * situational(player, target);
        float before = target.getHealth();
        target.damage(player.getDamageSources().playerAttack(player), dealt);
        DamageNumbers.show(player, target, before - target.getHealth());
        SetEffects.onHit(player, target, amount);
        gems(player, target, amount);
    }

    /** Bonuses that depend on the target or on the moment. */
    private static float situational(ServerPlayerEntity player, LivingEntity target) {
        float bonus = 1;
        if (ArmorSets.pieces(player, ArmorSets.SHADOWWRAP) >= 2) {
            Vec3d facing = Vec3d.fromPolar(0, target.getBodyYaw());
            Vec3d toPlayer = player.getPos().subtract(target.getPos()).multiply(1, 0, 1).normalize();
            if (facing.dotProduct(toPlayer) < -0.4) bonus += 0.25f;
        }
        if (AMBUSH.remove(player.getUuid())) bonus += 0.6f;
        if (AccessoryItem.worn(player, AccessoryItem.HUNTER) && target.getHealth() >= target.getMaxHealth() * 0.9f) bonus += 0.3f;
        if (AccessoryItem.worn(player, AccessoryItem.GAMBLER)) {
            float roll = player.getRandom().nextFloat();
            if (roll < 0.15f) bonus *= 2;
            else if (roll < 0.25f) bonus *= 0.5f;
        }
        return bonus;
    }

    private static final java.util.Set<UUID> AMBUSH = new java.util.HashSet<>();

    private static float aspectBonus(ServerPlayerEntity player) {
        return player.getMainHandStack().getOrDefault(ModItems.ASPECT, 0) == 1 ? 1.15f : 1f;
    }

    private static final Map<UUID, Integer> HITS = new HashMap<>();
    private static final Map<UUID, Integer> ECHOES = new HashMap<>();
    private static boolean echoing;

    /** Multistrike, Chain Arc and elemental infusions; guarded so they cannot feed each other. */
    private static void gems(ServerPlayerEntity player, LivingEntity target, float amount) {
        if (echoing) return;
        echoing = true;
        ItemStack weapon = player.getMainHandStack();
        if (Gems.has(weapon, "multistrike") && HITS.merge(player.getUuid(), 1, Integer::sum) % 3 == 0 && target.isAlive()) {
            hit(player, target, amount);
        }
        if (Gems.has(weapon, "chain_arc")) {
            targetsAround(target, 4).stream().limit(2).forEach(o -> {
                hit(player, o, amount * 0.4f);
                player.getServerWorld().spawnParticles(ParticleTypes.ELECTRIC_SPARK, o.getX(), o.getBodyY(0.5), o.getZ(), 10, 0.2, 0.4, 0.2, 0.05);
            });
        }
        if (AccessoryItem.worn(player, AccessoryItem.ECHO) && target.isAlive()
                && ECHOES.merge(player.getUuid(), 1, Integer::sum) % 3 == 0) {
            hit(player, target, amount * 0.5f);
        }
        if (AccessoryItem.worn(player, AccessoryItem.LEECH)) player.heal(Math.min(1.5f, amount * 0.04f));
        Element infusion = Gems.infusion(weapon);
        if (infusion != null) applyElement(player, target, infusion, amount);
        if (ArmorSets.pieces(player, ArmorSets.MOSSFANG) >= 4 && target.isAlive()) {
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60));
        }
        if (ArmorSets.pieces(player, ArmorSets.HOLLOW) >= 4 || Halls.boon(player, "blood_silk")) {
            player.heal(Math.min(2f, amount * 0.05f));
        }
        echoing = false;
    }

    /** Shadow Rift: the first skill hit after a dodge is a guaranteed crit. */
    public static boolean takeSureCrit(ServerPlayerEntity player) {
        return SURE_CRIT.remove(player.getUuid());
    }

    /** Marks the target, or triggers a reaction if it carries a different element. */
    public static void applyElement(ServerPlayerEntity player, LivingEntity target, Element element, float base) {
        if (!target.isAlive()) return;
        long now = target.getWorld().getTime();
        ServerWorld world = player.getServerWorld();
        world.spawnParticles(element.particle, target.getX(), target.getBodyY(0.6), target.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
        Mark mark = MARKS.get(target.getUuid());
        if (mark == null || mark.expires() < now || mark.element() == element) {
            MARKS.put(target.getUuid(), new Mark(element, now + MARK_TICKS));
            addSync(player, 3);
            return;
        }
        MARKS.remove(target.getUuid());
        react(player, target, mark.element(), element, base);
        addSync(player, 10);
    }

    private static boolean pair(Element a, Element b, Element x, Element y) {
        return (a == x && b == y) || (a == y && b == x);
    }

    private static void react(ServerPlayerEntity player, LivingEntity target, Element a, Element b, float base) {
        float mult;
        String name;
        ServerWorld world = player.getServerWorld();
        if (pair(a, b, Element.FIRE, Element.FROST)) {
            mult = 1.75f; name = "steam_melt";
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 40));
            world.spawnParticles(ParticleTypes.CLOUD, target.getX(), target.getBodyY(0.5), target.getZ(), 30, 0.6, 0.6, 0.6, 0.02);
        } else if (pair(a, b, Element.FIRE, Element.POISON)) {
            mult = 1.35f; name = "wildfire_blast";
            world.spawnParticles(ParticleTypes.EXPLOSION, target.getX(), target.getBodyY(0.5), target.getZ(), 3, 0.8, 0.4, 0.8, 0);
            for (LivingEntity other : targetsAround(target, 4)) {
                other.setOnFireFor(4);
                hit(player, other, base * 0.5f);
            }
        } else if (pair(a, b, Element.LIGHTNING, Element.FROST)) {
            mult = 1.30f; name = "shatter_shock";
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 2));
            for (LivingEntity other : targetsAround(target, 3)) hit(player, other, base * 0.4f);
        } else if (pair(a, b, Element.LIGHTNING, Element.POISON)) {
            mult = 1.25f; name = "venom_overload";
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 4));
            targetsAround(target, 4).stream().limit(3).forEach(o ->
                    o.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 80, 1)));
        } else if (a == Element.SILK || b == Element.SILK) {
            mult = 1.15f; name = "web_bind";
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 6));
        } else if (a == Element.SHADOW || b == Element.SHADOW) {
            mult = 1.25f; name = "eclipse_shift";
            player.heal(2);
        } else {
            return;
        }
        float bonus = base * (mult - 1f) * (inOverdrive(player) ? 1.5f : 1f) * Progress.reactionMultiplier(player);
        DamageNumbers.reaction(player);
        if (Gems.has(player.getMainHandStack(), "vampire_leech")) player.heal(1.5f);
        if (Progress.pieces(player, Progress.SUN) >= 4) {
            player.heal(2);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 100, 0));
        }
        if (name.equals("wildfire_blast") && Progress.pieces(player, Progress.VOLCANIC) >= 4) {
            NEXT_DODGE.remove(player.getUuid());
            sync(player);
        }
        hit(player, target, Math.max(1f, bonus));
        if (target instanceof LordEntity boss) boss.addStagger(name.equals("web_bind") ? 25 : 15);
        Fx.burst(world, target.getPos().add(0, target.getHeight() * 0.6, 0), a, b);
        world.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1f, 0.7f);
        player.sendMessage(Text.translatable("reaction.eightfold." + name).formatted(Formatting.GOLD, Formatting.BOLD), true);
    }

    public static void addSync(ServerPlayerEntity player, int amount) {
        if (inOverdrive(player)) return;
        float gain = 1 + Stats.of(player).get(Stat.SYNC) / 100;
        if (Gems.has(player.getMainHandStack(), "sync_surge")) gain *= 2;
        if (Halls.boon(player, "overcharge")) gain *= 2;
        int value = SYNC.getOrDefault(player.getUuid(), 0) + Math.round(amount * gain);
        if (value >= 100) {
            SYNC.put(player.getUuid(), 0);
            OVERDRIVE.put(player.getUuid(), player.getWorld().getTime() + OVERDRIVE_TICKS);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, OVERDRIVE_TICKS));
            player.sendMessage(Text.translatable("message.eightfold.overdrive").formatted(Formatting.YELLOW, Formatting.BOLD), true);
        } else {
            SYNC.put(player.getUuid(), value);
        }
        sync(player);
    }

    private static void sync(ServerPlayerEntity player) {
        long now = player.getWorld().getTime();
        UUID id = player.getUuid();
        ServerPlayNetworking.send(player, new StatusPayload(SYNC.getOrDefault(id, 0),
                (int) Math.max(0, OVERDRIVE.getOrDefault(id, 0L) - now),
                (int) Math.max(0, NEXT_DODGE.getOrDefault(id, 0L) - now)));
    }
}
