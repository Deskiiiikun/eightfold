package eightfold;

import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Shared boss rules: boss bar, stagger bar (+50% damage while staggered), phase 2 at half health. */
public abstract class LordEntity extends SpiderEntity {
    private final ServerBossBar bossBar;
    private final ServerBossBar staggerBar = new ServerBossBar(
            net.minecraft.text.Text.translatable("bossbar.eightfold.stagger"), BossBar.Color.YELLOW, BossBar.Style.PROGRESS);
    private int stagger;
    private int staggeredTicks;
    private static final TrackedData<Integer> PHASE = DataTracker.registerData(LordEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> SHIELDED = DataTracker.registerData(LordEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private final ServerBossBar taskBar = new ServerBossBar(net.minecraft.text.Text.empty(), BossBar.Color.WHITE, BossBar.Style.PROGRESS);
    private int gates;
    private BossTask task;
    private Vec3d home;
    private boolean introduced;
    private int heat, fightTicks;
    private final java.util.Set<java.util.UUID> touched = new java.util.HashSet<>();
    private int webTimer = 400, webTicks, webPresses;
    private boolean wasSneaking;
    private java.util.UUID webbed;
    private int slamTimer = 200, slamTicks;
    private Vec3d slamAt;

    protected LordEntity(EntityType<? extends LordEntity> type, World world, BossBar.Color color) {
        super(type, world);
        bossBar = new ServerBossBar(getDisplayName(), color, BossBar.Style.NOTCHED_10);
        setPersistent();
        staggerBar.setPercent(0);
        taskBar.setVisible(false);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(PHASE, 1);
        builder.add(SHIELDED, false);
    }

    /** 1, 2 or 3; drives the textures, the size and the attack speed. */
    public int phase() {
        return dataTracker.get(PHASE);
    }

    public boolean shielded() {
        return dataTracker.get(SHIELDED);
    }

    /** Arena centre: where the fight started. */
    public Vec3d home() {
        return home != null ? home : getPos();
    }

    private boolean threePhases() {
        int lord = Lords.indexOf(this);
        return lord == 2 || lord >= 5;
    }

    /** Health fraction at which the next shield goes up. */
    private float gate() {
        if (gates == 0) return threePhases() ? 0.66f : 0.55f;
        return threePhases() ? 0.33f : 0.25f;
    }

    public static DefaultAttributeContainer.Builder attributes(double health, double damage, double speed) {
        return SpiderEntity.createSpiderAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1);
    }

    /** Boss specific attacks, called every tick while not staggered. */
    protected abstract void attackTick(ServerWorld world, boolean phase2);

    protected void interrupt() {}

    private boolean apex;

    /** Chaos Cocoon version: more health, harder hits, faster second phase, doubled loot. */
    public void makeApex() {
        apex = true;
        var health = getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health != null) health.setBaseValue(health.getBaseValue() * 1.5);
        var attack = getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (attack != null) attack.setBaseValue(attack.getBaseValue() * 1.25);
        setHealth(getMaxHealth());
        setCustomName(net.minecraft.text.Text.translatable("entity.eightfold.apex", getType().getName()));
        bossBar.setName(getCustomName());
    }

    @Override
    public void writeCustomDataToNbt(net.minecraft.nbt.NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("Apex", apex);
        nbt.putInt("Gates", gates);
        nbt.putInt("Heat", heat);
        nbt.putInt("Phase", phase());
        if (home != null) {
            nbt.putDouble("HomeX", home.x);
            nbt.putDouble("HomeY", home.y);
            nbt.putDouble("HomeZ", home.z);
        }
    }

    @Override
    public void readCustomDataFromNbt(net.minecraft.nbt.NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        apex = nbt.getBoolean("Apex");
        gates = nbt.getInt("Gates");
        heat = nbt.getInt("Heat");
        dataTracker.set(PHASE, Math.max(1, nbt.getInt("Phase")));
        if (nbt.contains("HomeX")) home = new Vec3d(nbt.getDouble("HomeX"), nbt.getDouble("HomeY"), nbt.getDouble("HomeZ"));
        if (hasCustomName()) bossBar.setName(getDisplayName());
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        int lord = Lords.indexOf(this);
        if (lord >= 0 && getWorld() instanceof ServerWorld world) {
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.squaredDistanceTo(this) >= 64 * 64) continue;
                Progress.defeated(player, lord);
                if (introduced) Journey.bossDown(player, lord, fightTicks, !touched.contains(player.getUuid()), heat);
            }
        }
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        int lord = Lords.indexOf(this);
        int times = apex ? 2 : 1;
        dropStack(new net.minecraft.item.ItemStack(ModItems.HEART_SHARD, 2 * times));
        dropStack(new net.minecraft.item.ItemStack(ModItems.ARTIFACT_DUST, 6 * times));
        for (int i = 0; i < 2 * times; i++) {
            dropStack(Rarity.roll(new net.minecraft.item.ItemStack(ModItems.ARTIFACTS.get(random.nextInt(ModItems.ARTIFACTS.size()))),
                    random, apex ? 3 : 1));
        }
        dropStack(new net.minecraft.item.ItemStack(ModItems.ACCESSORIES.get(random.nextInt(ModItems.ACCESSORIES.size()))));
        dropStack(new net.minecraft.item.ItemStack(ModItems.GEMS.get(random.nextInt(ModItems.GEMS.size()))));
        if (lord >= 0) {
            dropStack(new net.minecraft.item.ItemStack(ModItems.TROPHIES.get(lord)));
            for (int i = 0; i < times; i++) {
                dropStack(Rarity.roll(new net.minecraft.item.ItemStack(ArmorSets.ITEMS.get((lord + 1) * 4 + random.nextInt(4))),
                        random, apex ? 3 : 1));
            }
        }
    }

    protected void circle(ServerWorld world, Vec3d c, double radius, ParticleEffect particle) {
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            world.spawnParticles(particle, c.x + Math.cos(a) * radius, c.y + 0.2, c.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    protected static double flatDistance(Vec3d a, Vec3d b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    protected boolean hurt(ServerPlayerEntity player, float amount) {
        return player.damage(getDamageSources().mobAttack(this), amount);
    }

    protected void cue(ServerWorld world, SoundEvent sound, float pitch) {
        world.playSound(null, getX(), getY(), getZ(), sound, SoundCategory.HOSTILE, 1.8f, pitch);
    }
    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 12f));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    public void addStagger(int amount) {
        if (staggeredTicks > 0) return;
        stagger = Math.min(100, stagger + amount);
        if (stagger >= 100) {
            stagger = 0;
            staggeredTicks = 70;
            interrupt();
            addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 70, 9));
            playSound(SoundEvents.ITEM_SHIELD_BREAK, 2f, 0.6f);
        }
        staggerBar.setPercent(stagger / 100f);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (shielded() && !source.isIn(net.minecraft.registry.tag.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (!getWorld().isClient) playSound(SoundEvents.ITEM_SHIELD_BLOCK, 1f, 0.7f);
            return false;
        }
        if (staggeredTicks > 0) amount *= 1.5f;
        // a single huge hit may not skip past a shield gate
        if (gates < 2 && !source.isIn(net.minecraft.registry.tag.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount = Math.min(amount, Math.max(1f, getHealth() - getMaxHealth() * gate() + 1f));
        }
        return super.damage(source, amount);
    }

    @Override
    public boolean tryAttack(net.minecraft.entity.Entity target) {
        return staggeredTicks == 0 && super.tryAttack(target);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        ServerWorld world = (ServerWorld) getWorld();
        bossBar.setPercent(getHealth() / getMaxHealth());
        if (!introduced && getTarget() instanceof ServerPlayerEntity) introduce(world);
        if (introduced) {
            fightTicks++;
            for (ServerPlayerEntity p : BossTask.players(this, world)) {
                if (p.hurtTime > 0) touched.add(p.getUuid());
            }
        }
        if (task != null) {
            runTask(world);
            return;
        }
        if (staggeredTicks > 0) {
            staggeredTicks--;
            world.spawnParticles(ParticleTypes.CRIT, getX(), getBodyY(1), getZ(), 2, 0.8, 0.2, 0.8, 0.1);
            return;
        }
        if (introduced && gates < 2 && getHealth() <= getMaxHealth() * gate() + 1f) {
            startTask(world);
            return;
        }
        boolean phase2 = phase() >= 2;
        attackTick(world, phase2);
        if (phase2) webGrab(world);
        slam(world);
        if (phase() >= 3 && age % 2 == 0 || apex && phase2 && age % 3 == 0) attackTick(world, true);
    }

    private void introduce(ServerWorld world) {
        introduced = true;
        home = getPos();
        int wanted = 0;
        for (ServerPlayerEntity p : BossTask.players(this, world)) wanted = Math.max(wanted, Progress.of(p).heat);
        if (heat == 0 && wanted > 0) {
            heat = wanted;
            var health = getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            var attack = getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
            if (health != null) health.setBaseValue(Math.min(1024, health.getBaseValue() * (1 + 0.25 * heat)));
            if (attack != null) attack.setBaseValue(attack.getBaseValue() * (1 + 0.15 * heat));
            setHealth(getMaxHealth());
        }
        for (ServerPlayerEntity p : BossTask.players(this, world)) {
            p.networkHandler.sendPacket(new TitleS2CPacket(getDisplayName()));
            p.networkHandler.sendPacket(new SubtitleS2CPacket(net.minecraft.text.Text.translatable("intro.eightfold." + Lords.NAMES[Math.max(0, Lords.indexOf(this))])));
        }
        cue(world, SoundEvents.ENTITY_WARDEN_EMERGE, 1.2f);
        shake(world, 24, 1.5f);
    }

    private void startTask(ServerWorld world) {
        interrupt();
        dataTracker.set(SHIELDED, true);
        setHealth(getMaxHealth() * gate());
        task = BossTask.create(Math.max(0, Lords.indexOf(this)), gates);
        task.start(this, world);
        taskBar.setName(task.title());
        taskBar.setVisible(true);
        for (ServerPlayerEntity p : BossTask.players(this, world)) {
            p.networkHandler.sendPacket(new TitleS2CPacket(net.minecraft.text.Text.empty()));
            p.networkHandler.sendPacket(new SubtitleS2CPacket(task.title()));
        }
        cue(world, SoundEvents.BLOCK_BEACON_ACTIVATE, 0.6f);
    }

    private void runTask(ServerWorld world) {
        getNavigation().stop();
        if (age % 3 == 0) {
            for (int i = 0; i < 12; i++) {
                double a = age * 0.12 + Math.PI * i / 6;
                world.spawnParticles(ParticleTypes.WAX_OFF, getX() + Math.cos(a) * getWidth() * 0.8, getBodyY(0.3 + (i % 3) * 0.3),
                        getZ() + Math.sin(a) * getWidth() * 0.8, 1, 0, 0, 0, 0);
            }
        }
        BossTask.Result result = task.tick(this, world);
        taskBar.setPercent(Math.max(0, Math.min(1, task.progress())));
        if (result == BossTask.Result.RUNNING) {
            // nobody left to do it: drop the task so the arena is restored
            if (BossTask.players(this, world).isEmpty()) endTask(world);
            return;
        }
        endTask(world);
        if (result == BossTask.Result.WON) {
            gates++;
            if (gates == 1 || threePhases()) dataTracker.set(PHASE, phase() + 1);
            staggeredTicks = 160;
            addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 160, 9));
            circle(world, getPos(), 4, ParticleTypes.FLASH);
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getBodyY(0.5), getZ(), 1, 0, 0, 0, 0);
            cue(world, SoundEvents.ENTITY_WITHER_BREAK_BLOCK, 0.7f);
            shake(world, 16, 2.5f);
            for (ServerPlayerEntity p : BossTask.players(this, world)) {
                p.sendMessage(net.minecraft.text.Text.translatable("task.eightfold.broken"), true);
            }
        } else {
            heal(getMaxHealth() * 0.08f);
            cue(world, SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 1f);
            for (ServerPlayerEntity p : BossTask.players(this, world)) {
                BossTask.punish(this, p, 8f);
                p.sendMessage(net.minecraft.text.Text.translatable("task.eightfold.failed"), true);
            }
        }
    }

    private void endTask(ServerWorld world) {
        if (task == null) return;
        task.end(this, world);
        task = null;
        taskBar.setVisible(false);
        dataTracker.set(SHIELDED, false);
    }

    /** Phase 2 onwards: a web pins one player until they tap sneak five times. */
    private void webGrab(ServerWorld world) {
        if (webbed != null) {
            ServerPlayerEntity p = world.getServer().getPlayerManager().getPlayer(webbed);
            if (p == null || !p.isAlive()) {
                webbed = null;
                return;
            }
            boolean sneaking = p.isSneaking();
            if (sneaking && !wasSneaking) webPresses++;
            wasSneaking = sneaking;
            p.setVelocity(0, Math.min(0, p.getVelocity().y), 0);
            p.velocityModified = true;
            p.sendMessage(net.minecraft.text.Text.translatable("qte.eightfold.web", webPresses, 5), true);
            if (age % 3 == 0) world.spawnParticles(ParticleTypes.ITEM_COBWEB, p.getX(), p.getBodyY(0.4), p.getZ(), 6, 0.3, 0.4, 0.3, 0);
            if (webPresses >= 5) {
                webbed = null;
            } else if (--webTicks <= 0) {
                webbed = null;
                BossTask.punish(this, p, 10f);
            }
            return;
        }
        if (--webTimer > 0 || !(getTarget() instanceof ServerPlayerEntity p)) return;
        webTimer = 500 - phase() * 60;
        webbed = p.getUuid();
        webTicks = 70;
        webPresses = 0;
        wasSneaking = p.isSneaking();
        cue(world, SoundEvents.ENTITY_SPIDER_AMBIENT, 0.5f);
    }

    protected void shake(ServerWorld world, int ticks, float strength) {
        for (ServerPlayerEntity p : BossTask.players(this, world)) {
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new ShakePayload(ticks, strength));
        }
    }

    /** A marked circle that fills, then bursts: move out before it does. */
    private void slam(ServerWorld world) {
        if (slamTicks > 0) {
            slamTicks--;
            if (slamTicks % 3 == 0) {
                circle(world, slamAt, 3.5, ParticleTypes.CRIT);
                circle(world, slamAt, 3.5 * (30 - slamTicks) / 30, ParticleTypes.SMOKE);
            }
            if (slamTicks > 0) return;
            for (ServerPlayerEntity p : BossTask.players(this, world)) {
                if (flatDistance(p.getPos(), slamAt) < 3.5 && Math.abs(p.getY() - slamAt.y) < 2.5 && hurt(p, 9f)) {
                    p.addVelocity(0, 0.6, 0);
                    p.velocityModified = true;
                }
            }
            world.spawnParticles(ParticleTypes.EXPLOSION, slamAt.x, slamAt.y + 0.5, slamAt.z, 6, 1.5, 0.3, 1.5, 0);
            world.playSound(null, slamAt.x, slamAt.y, slamAt.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.4f, 0.6f);
            shake(world, 8, 1.6f);
            return;
        }
        if (--slamTimer > 0 || !(getTarget() instanceof ServerPlayerEntity p)) return;
        slamTimer = 260 - phase() * 50;
        slamAt = p.getPos();
        slamTicks = 30;
        cue(world, SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, 0.7f);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (getWorld() instanceof ServerWorld world) endTask(world);
        super.remove(reason);
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        bossBar.addPlayer(player);
        staggerBar.addPlayer(player);
        taskBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        bossBar.removePlayer(player);
        staggerBar.removePlayer(player);
        taskBar.removePlayer(player);
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }
}
