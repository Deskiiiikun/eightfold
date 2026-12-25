package eightfold;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Key-triggered abilities and the four-piece armour effects. */
public final class Abilities {
    public static final int BURST = 0, STANCE = 1, FLASK = 2, AIR_JUMP = 3, WEB_LEAP = 4;
    public static final String[] STANCES = {"primer", "sniper", "weaver", "aegis", "leech", "decoy"};

    private record Decoy(ServerPlayerEntity owner, Vec3d pos, long at) {}

    private static final List<Decoy> DECOYS = new ArrayList<>();

    private Abilities() {}

    public static void init() {
        PayloadTypeRegistry.playC2S().register(AbilityPayload.ID, AbilityPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AbilityPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (!player.isAlive() || player.isSpectator()) return;
            switch (payload.kind()) {
                case BURST -> burst(player);
                case STANCE -> setStance(player, (Progress.of(player).stance + 1) % STANCES.length);
                case FLASK -> flask(player);
                case AIR_JUMP -> {
                    if (ArmorSets.pieces(player, ArmorSets.SKYSTRIDER) >= 4) {
                        player.fallDistance = 0;
                        player.getServerWorld().spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 12, 0.3, 0.05, 0.3, 0.02);
                    }
                }
                case WEB_LEAP -> {
                    if (player.getVehicle() instanceof SpiderPartnerEntity) {
                        player.fallDistance = 0;
                        player.getServerWorld().spawnParticles(ParticleTypes.END_ROD, player.getX(), player.getY(), player.getZ(), 20, 0.6, 0.1, 0.6, 0.05);
                        player.getServerWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_SPIDER_STEP, SoundCategory.PLAYERS, 2f, 0.6f);
                    }
                }
                case 5 -> partnerMenu(player);
                case Journey.WEB_HOOK -> Journey.webHook(player);
                default -> { }
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> DECOYS.clear());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (Iterator<Decoy> it = DECOYS.iterator(); it.hasNext(); ) {
                Decoy decoy = it.next();
                ServerWorld world = decoy.owner.getServerWorld();
                if (world.getTime() < decoy.at) {
                    world.spawnParticles(ParticleTypes.WITCH, decoy.pos.x, decoy.pos.y + 1, decoy.pos.z, 3, 0.2, 0.6, 0.2, 0);
                    continue;
                }
                it.remove();
                world.spawnParticles(ParticleTypes.EXPLOSION, decoy.pos.x, decoy.pos.y + 1, decoy.pos.z, 3, 0.5, 0.3, 0.5, 0);
                world.playSound(null, decoy.pos.x, decoy.pos.y, decoy.pos.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.8f, 1.3f);
                world.getEntitiesByClass(LivingEntity.class, new net.minecraft.util.math.Box(decoy.pos, decoy.pos).expand(4),
                        Combat::isValidTarget).forEach(t -> Combat.hit(decoy.owner, t, 12));
            }
            server.getPlayerManager().getPlayerList().forEach(player -> {
                if (player.isAlive() && !player.isSpectator()) Journey.tick(player);
            });
            if (server.getTicks() % 20 != 13) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) armor(player, server.getTicks());
        });
    }

    private static void effect(ServerPlayerEntity player, net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect> effect, int ticks, int amplifier) {
        player.addStatusEffect(new StatusEffectInstance(effect, ticks, amplifier, true, false, true));
    }

    private static void armor(ServerPlayerEntity player, int ticks) {
        if (ArmorSets.pieces(player, ArmorSets.MOSSFANG) >= 2) {
            player.removeStatusEffect(StatusEffects.POISON);
        }
        if (ArmorSets.pieces(player, ArmorSets.MAGMAPLATE) >= 2) effect(player, StatusEffects.FIRE_RESISTANCE, 60, 0);
        // once every 15 seconds (the check runs once a second)
        if (ArmorSets.pieces(player, ArmorSets.FROSTMONARCH) >= 4 && ticks % 300 == 13) effect(player, StatusEffects.ABSORPTION, 300, 1);
        if (ArmorSets.pieces(player, ArmorSets.SUNFORGED) >= 4 && Combat.inOverdrive(player)) {
            player.heal(1);
            effect(player, StatusEffects.STRENGTH, 40, 0);
        }
        if (ArmorSets.pieces(player, ArmorSets.STORMSTRIDE) >= 4 && ticks % 100 == 13) {
            LivingEntity target = player.getAttacking();
            if (target != null && Combat.isValidTarget(target) && player.age - player.getLastAttackTime() < 100) {
                var bolt = net.minecraft.entity.EntityType.LIGHTNING_BOLT.create(player.getServerWorld());
                if (bolt != null) {
                    bolt.setCosmetic(true);
                    bolt.refreshPositionAfterTeleport(target.getPos());
                    player.getServerWorld().spawnEntity(bolt);
                    Combat.hit(player, target, 10);
                }
            }
        }
    }

    public static void onDodge(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        if (ArmorSets.pieces(player, ArmorSets.RIFTPHANTOM) >= 4) {
            DECOYS.add(new Decoy(player, player.getPos(), world.getTime() + 20));
        }
        if (ArmorSets.pieces(player, ArmorSets.MAGMAPLATE) >= 4) {
            for (LivingEntity target : Combat.targetsAround(player, 3.5)) target.setOnFireFor(5);
            Fx.shockwave(world, player.getPos(), Element.FIRE, 3);
        }
        if (Halls.boon(player, "rift_magnet")) {
            for (LivingEntity target : Combat.targetsAround(player, 8)) {
                if (target instanceof LordEntity) continue;
                Vec3d pull = player.getPos().subtract(target.getPos()).multiply(0.2);
                target.setVelocity(pull.x, 0.2, pull.z);
                target.velocityModified = true;
            }
        }
    }

    private static SpiderPartnerEntity partner(ServerPlayerEntity player) {
        var mine = player.getServerWorld().getEntitiesByType(ModEntities.SPIDER_PARTNER,
                e -> player.getUuid().equals(e.getOwnerUuid()));
        return mine.isEmpty() ? null : mine.get(0);
    }

    /** Overdrive Duo Burst: spends the rest of Overdrive on one huge finisher. */
    private static void burst(ServerPlayerEntity player) {
        SpiderPartnerEntity partner = partner(player);
        if (partner == null || !Combat.inOverdrive(player)) {
            player.sendMessage(Text.translatable("message.eightfold.no_burst").formatted(Formatting.GRAY), true);
            return;
        }
        Combat.endOverdrive(player);
        ServerWorld world = player.getServerWorld();
        Element element = partner.element();
        boolean sovereign = Progress.of(player).partnerStage() >= 4;
        double radius = sovereign ? 12 : 8;
        float damage = (sovereign ? 40 : 20) * Progress.partnerMultiplier(player);
        for (LivingEntity target : Combat.targetsAround(player, radius)) {
            Combat.hit(player, target, damage);
            Combat.applyElement(player, target, element, damage);
        }
        for (int i = 1; i <= 3; i++) Fx.shockwave(world, player.getPos(), element, radius * i / 3);
        Fx.helix(world, player.getPos(), element);
        Fx.helix(world, partner.getPos(), Element.SILK);
        // a great spectral spider drawn in light
        for (int leg = 0; leg < 8; leg++) {
            double a = Math.PI * 2 * leg / 8 + Math.PI / 8;
            for (int i = 0; i < 24; i++) {
                double d = i * radius / 24, h = Math.sin(Math.PI * i / 24) * 3.5 + 0.5;
                world.spawnParticles(Fx.dust(element, 2f), player.getX() + Math.cos(a) * d, player.getY() + h,
                        player.getZ() + Math.sin(a) * d, 1, 0, 0, 0, 0);
            }
        }
        world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1f, 1.3f);
    }

    private static void flask(ServerPlayerEntity player) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isOf(ModItems.COMBAT_FLASK) && FlaskItem.charges(stack) > 0
                    && player.getHealth() < player.getMaxHealth() && !player.getItemCooldownManager().isCoolingDown(stack.getItem())) {
                player.heal(8);
                stack.set(ModItems.CHARGES, FlaskItem.charges(stack) - 1);
                player.getItemCooldownManager().set(stack.getItem(), 30);
                FlaskItem.onDrink(player);
                return;
            }
        }
    }

    public static void setStance(ServerPlayerEntity player, int stance) {
        Progress.of(player).stance = Math.floorMod(stance, STANCES.length);
        Progress.dirty(player);
        player.sendMessage(Text.translatable("stance.eightfold." + STANCES[Progress.of(player).stance]).formatted(Formatting.AQUA), true);
    }

    public static void partnerMenu(ServerPlayerEntity player) {
        ProgressState.Entry entry = Progress.of(player);
        Dialogue.Menu menu = new Dialogue.Menu(Text.translatable("partner.eightfold.stage" + entry.partnerStage()),
                Text.translatable("partner.eightfold.info", entry.lordsDown(),
                        Text.translatable("stance.eightfold." + STANCES[entry.stance])));
        var icons = new net.minecraft.item.Item[]{Items.BLAZE_POWDER, Items.SPIDER_EYE, Items.COBWEB, Items.SHIELD,
                Items.GHAST_TEAR, Items.ARMOR_STAND};
        for (int i = 0; i < STANCES.length; i++) {
            int stance = i;
            menu.add(Text.translatable("stance.eightfold." + STANCES[i]), icons[i], () -> setStance(player, stance));
        }
        Dialogue.open(player, menu);
    }
}
