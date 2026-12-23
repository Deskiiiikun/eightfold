package eightfold;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class ForestFangEntity extends LordEntity {
    private static final int TELEGRAPH = 24; // 1.2s
    private static final double RADIUS = 6;
    private int attackTimer = 100;
    private int telegraph;
    private double ringX, ringY, ringZ, gapAngle;

    public ForestFangEntity(EntityType<? extends ForestFangEntity> type, World world) {
        super(type, world, BossBar.Color.GREEN);
    }

    @Override
    protected void interrupt() {
        telegraph = 0;
    }

    @Override
    protected void attackTick(ServerWorld world, boolean phase2) {
        LivingEntity target = getTarget();
        if (phase2 && target != null) sporePods(world);

        if (telegraph > 0) {
            telegraph--;
            if (telegraph % 4 == 0) drawRing(world);
            if (telegraph == 0) erupt(world);
            return;
        }
        if (target != null && --attackTimer <= 0) {
            attackTimer = phase2 ? 100 : 160;
            telegraph = TELEGRAPH;
            ringX = target.getX();
            ringY = target.getY();
            ringZ = target.getZ();
            gapAngle = random.nextDouble() * Math.PI * 2;
            world.playSound(null, ringX, ringY, ringZ, SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, SoundCategory.HOSTILE, 1.5f, 1f);
        }
    }

    private final java.util.List<java.util.UUID> pods = new java.util.ArrayList<>();
    private int podTimer = 40;

    /** Spore pods: knock one into the Fang to stagger it. */
    private void sporePods(ServerWorld world) {
        for (var it = pods.iterator(); it.hasNext(); ) {
            var pod = world.getEntity(it.next());
            if (pod == null || !pod.isAlive()) {
                it.remove();
            } else if (getBoundingBox().expand(0.6).intersects(pod.getBoundingBox())) {
                world.spawnParticles(ParticleTypes.EXPLOSION, pod.getX(), pod.getY() + 0.5, pod.getZ(), 4, 0.6, 0.4, 0.6, 0);
                pod.discard();
                it.remove();
                addStagger(60);
            }
        }
        if (--podTimer > 0 || pods.size() >= 3) return;
        podTimer = 140;
        var pod = net.minecraft.entity.EntityType.SLIME.create(world);
        if (pod == null) return;
        double a = random.nextDouble() * Math.PI * 2;
        pod.setSize(2, true);
        pod.refreshPositionAndAngles(getX() + Math.cos(a) * 6, getY() + 0.5, getZ() + Math.sin(a) * 6, 0, 0);
        var speed = pod.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(0);
        pod.setCustomName(net.minecraft.text.Text.translatable("entity.eightfold.spore_pod"));
        world.spawnEntity(pod);
        pods.add(pod.getUuid());
    }

    private boolean inGap(double angle) {
        double diff = Math.atan2(Math.sin(angle - gapAngle), Math.cos(angle - gapAngle));
        return Math.abs(diff) < 0.55;
    }

    private void drawRing(ServerWorld world) {
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            if (inGap(a)) continue;
            world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, ringX + Math.cos(a) * RADIUS, ringY + 0.2,
                    ringZ + Math.sin(a) * RADIUS, 1, 0, 0, 0, 0);
        }
    }

    /** Anyone still inside the circle, or crossing its edge outside the gap, is hurt. */
    private void erupt(ServerWorld world) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            double dx = player.getX() - ringX;
            double dz = player.getZ() - ringZ;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > RADIUS + 0.5 || Math.abs(player.getY() - ringY) > 3) continue;
            if (d > RADIUS - 1 && inGap(Math.atan2(dz, dx))) continue;
            if (player.damage(getDamageSources().mobAttack(this), 10f)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 80));
            }
        }
        for (int i = 0; i < 60; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double d = Math.sqrt(random.nextDouble()) * RADIUS;
            world.spawnParticles(ParticleTypes.ITEM_SLIME, ringX + Math.cos(a) * d, ringY + 0.3, ringZ + Math.sin(a) * d, 4, 0.1, 0.4, 0.1, 0.1);
        }
        world.playSound(null, ringX, ringY, ringZ, SoundEvents.BLOCK_GRASS_BREAK, SoundCategory.HOSTILE, 2f, 0.5f);
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new ItemStack(ModItems.AWAKENING_CORE, 2));
        dropStack(new ItemStack(ModItems.SILK_ECHO, 8));
        dropStack(new ItemStack(ModItems.SKY_KEY));
    }
}
