package eightfold;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One thing the player has to do while a Lord is shielded: break blocks, take cover,
 * hold a circle or stop adds. Every block it places is restored when it ends.
 */
public abstract class BossTask {
    public enum Result { RUNNING, WON, LOST }

    protected final String key;
    protected final int limit;
    protected int ticks;
    private final Map<BlockPos, BlockState> placed = new LinkedHashMap<>();

    protected BossTask(String key, int seconds) {
        this.key = key;
        this.limit = seconds * 20;
    }

    public Text title() {
        return Text.translatable("task.eightfold." + key);
    }

    /** 0..1, shown on the task bar. */
    public float progress() {
        return 1f - (float) ticks / limit;
    }

    public void start(LordEntity boss, ServerWorld world) {}

    public final Result tick(LordEntity boss, ServerWorld world) {
        ticks++;
        Result result = step(boss, world);
        if (result == Result.RUNNING && ticks >= limit) return Result.LOST;
        return result;
    }

    protected abstract Result step(LordEntity boss, ServerWorld world);

    public void end(LordEntity boss, ServerWorld world) {
        placed.forEach((pos, state) -> world.setBlockState(pos, state, Block.NOTIFY_ALL));
        placed.clear();
    }

    protected void place(ServerWorld world, BlockPos pos, Block block) {
        placed.putIfAbsent(pos.toImmutable(), world.getBlockState(pos));
        world.setBlockState(pos, block.getDefaultState(), Block.NOTIFY_ALL);
    }

    /** First free block above the floor near (x, z), looking around the arena's height. */
    protected static BlockPos floor(ServerWorld world, Vec3d center, double x, double z) {
        BlockPos.Mutable pos = BlockPos.ofFloored(x, center.y + 4, z).mutableCopy();
        for (int i = 0; i < 12 && world.getBlockState(pos.down()).isReplaceable(); i++) pos.move(0, -1, 0);
        return pos.toImmutable();
    }

    static List<ServerPlayerEntity> players(LordEntity boss, ServerWorld world) {
        return world.getPlayers(p -> !p.isSpectator() && p.squaredDistanceTo(boss) < 40 * 40);
    }

    static void ring(ServerWorld world, Vec3d c, double radius, ParticleEffect particle) {
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            world.spawnParticles(particle, c.x + Math.cos(a) * radius, c.y + 0.25, c.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    static void punish(LordEntity boss, ServerPlayerEntity player, float amount) {
        player.damage(boss.getDamageSources().magic(), Math.min(amount, player.getMaxHealth() * 0.5f));
    }

    /** Break the right blocks, leave the decoys alone. */
    public static class Break extends BossTask {
        private final Block[] targets, decoys;
        private final boolean ordered, oneAtATime, marked;
        private final double radius;
        private final int height;
        private final List<BlockPos> goals = new ArrayList<>(), traps = new ArrayList<>();
        private int broken;

        public Break(String key, int seconds, Block[] targets, Block[] decoys, double radius, int height,
                       boolean ordered, boolean oneAtATime, boolean marked) {
            super(key, seconds);
            this.targets = targets;
            this.decoys = decoys;
            this.radius = radius;
            this.height = height;
            this.ordered = ordered;
            this.oneAtATime = oneAtATime;
            this.marked = marked;
        }

        @Override
        public void start(LordEntity boss, ServerWorld world) {
            int total = targets.length + decoys.length;
            List<Integer> slots = new ArrayList<>();
            for (int i = 0; i < total; i++) slots.add(i);
            java.util.Collections.shuffle(slots, new java.util.Random(boss.getRandom().nextLong()));
            double turn = boss.getRandom().nextDouble() * Math.PI * 2;
            for (int i = 0; i < total; i++) {
                double a = turn + Math.PI * 2 * slots.get(i) / total;
                BlockPos base = floor(world, boss.home(), boss.home().x + Math.cos(a) * radius, boss.home().z + Math.sin(a) * radius);
                for (int y = 0; y < height; y++) place(world, base.up(y), net.minecraft.block.Blocks.CHISELED_STONE_BRICKS);
                BlockPos top = base.up(height);
                (i < targets.length ? goals : traps).add(top);
                if (!oneAtATime || i == 0) place(world, top, i < targets.length ? targets[i] : decoys[i - targets.length]);
                world.spawnParticles(ParticleTypes.END_ROD, top.getX() + 0.5, top.getY() + 1, top.getZ() + 0.5, 12, 0.2, 0.6, 0.2, 0.02);
            }
        }

        @Override
        protected Result step(LordEntity boss, ServerWorld world) {
            for (BlockPos trap : new ArrayList<>(traps)) {
                if (world.getBlockState(trap).isAir()) {
                    for (ServerPlayerEntity p : players(boss, world)) {
                        punish(boss, p, 6f);
                        p.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60));
                    }
                    traps.remove(trap);
                    ticks += 100;
                }
            }
            for (int i = broken; i < goals.size(); i++) {
                BlockPos pos = goals.get(i);
                if (!world.getBlockState(pos).isAir()) continue;
                if (ordered && i != broken) {
                    place(world, pos, targets[i]);
                    for (ServerPlayerEntity p : players(boss, world)) punish(boss, p, 4f);
                    continue;
                }
                java.util.Collections.swap(goals, i, broken);
                if (!ordered) {
                    Block moved = targets[i];
                    targets[i] = targets[broken];
                    targets[broken] = moved;
                }
                broken++;
                world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 2f, 0.8f + broken * 0.2f);
                if (oneAtATime && broken < goals.size()) place(world, goals.get(broken), targets[broken]);
            }
            if (marked && ticks % 5 == 0 && broken < goals.size()) {
                BlockPos p = goals.get(broken);
                world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.01);
            }
            return broken >= goals.size() ? Result.WON : Result.RUNNING;
        }

        @Override
        public float progress() {
            return (float) broken / Math.max(1, goals.size());
        }
    }

    /** Waves: hide behind something (or sneak, if allowed) before each blast. */
    public static class Shelter extends BossTask {
        private static final int WAVE = 80;
        private final int waves;
        private final boolean sneakCounts;
        private int survived, clock;

        public Shelter(String key, int waves, boolean sneakCounts) {
            super(key, 60);
            this.waves = waves;
            this.sneakCounts = sneakCounts;
        }

        @Override
        public void start(LordEntity boss, ServerWorld world) {
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 2 * i + Math.PI / 4;
                BlockPos base = floor(world, boss.home(), boss.home().x + Math.cos(a) * 7, boss.home().z + Math.sin(a) * 7);
                for (int y = 0; y < 3; y++) place(world, base.up(y), net.minecraft.block.Blocks.COBBLED_DEEPSLATE);
            }
        }

        @Override
        protected Result step(LordEntity boss, ServerWorld world) {
            clock++;
            Vec3d eye = boss.getPos().add(0, 1.4, 0);
            if (clock % 20 == 0 && clock < WAVE) {
                for (ServerPlayerEntity p : players(boss, world)) {
                    p.sendMessage(Text.translatable("task.eightfold.count", (WAVE - clock) / 20), true);
                }
                world.playSound(null, boss.getBlockPos(), SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.HOSTILE, 2f, 0.5f);
            }
            if (clock % 3 == 0) ring(world, boss.getPos(), 14.0 * clock / WAVE, ParticleTypes.CLOUD);
            if (clock < WAVE) return Result.RUNNING;
            clock = 0;
            boolean safe = true;
            for (ServerPlayerEntity p : players(boss, world)) {
                boolean covered = world.raycast(new RaycastContext(eye, p.getPos().add(0, 0.6, 0),
                        RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, boss)).getType() == HitResult.Type.BLOCK;
                if (covered || sneakCounts && p.isSneaking()) continue;
                safe = false;
                punish(boss, p, 8f);
                p.takeKnockback(1.6, boss.getX() - p.getX(), boss.getZ() - p.getZ());
                p.velocityModified = true;
            }
            world.playSound(null, boss.getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 2f, 0.8f);
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, eye.x, eye.y, eye.z, 1, 0, 0, 0, 0);
            if (safe) survived++;
            return survived >= waves ? Result.WON : Result.RUNNING;
        }

        @Override
        public float progress() {
            return (float) survived / waves;
        }
    }

    /** Stand in the drifting golden circle (optionally sneaking) until it fills. */
    public static class Zone extends BossTask {
        private final int needed;
        private final boolean sneak;
        private final double drift;
        private int held;
        private Vec3d spot;

        public Zone(String key, int seconds, boolean sneak, double drift) {
            super(key, 45);
            this.needed = seconds * 20;
            this.sneak = sneak;
            this.drift = drift;
        }

        @Override
        protected Result step(LordEntity boss, ServerWorld world) {
            double a = drift == 0 ? (ticks / 160) * 2.4 : ticks * drift;
            BlockPos base = floor(world, boss.home(), boss.home().x + Math.cos(a) * 6, boss.home().z + Math.sin(a) * 6);
            spot = Vec3d.ofBottomCenter(base);
            if (ticks % 4 == 0) {
                ring(world, spot, 2.2, ParticleTypes.WAX_ON);
                world.spawnParticles(ParticleTypes.END_ROD, spot.x, spot.y + 1.5, spot.z, 2, 0.1, 1, 0.1, 0);
            }
            boolean inside = false;
            for (ServerPlayerEntity p : players(boss, world)) {
                boolean in = p.getPos().squaredDistanceTo(spot) < 2.4 * 2.4;
                inside |= in && (!sneak || p.isSneaking());
                if (!in && ticks % 30 == 0) punish(boss, p, 2f);
            }
            if (inside) held++;
            return held >= needed ? Result.WON : Result.RUNNING;
        }

        @Override
        public float progress() {
            return (float) held / needed;
        }
    }

    /** Kill the summoned creatures; with "march", stop them before they reach the Lord. */
    public static class Adds extends BossTask {
        private final EntityType<? extends MobEntity> type;
        private final int count;
        private final boolean march, shadow;
        private final List<UUID> alive = new ArrayList<>();

        public Adds(String key, int seconds, EntityType<? extends MobEntity> type, int count, boolean march, boolean shadow) {
            super(key, seconds);
            this.type = type;
            this.count = count;
            this.march = march;
            this.shadow = shadow;
        }

        @Override
        public void start(LordEntity boss, ServerWorld world) {
            for (int i = 0; i < count; i++) {
                MobEntity mob = type.create(world);
                if (mob == null) continue;
                double a = Math.PI * 2 * i / count, r = march ? 10 : 6;
                Vec3d at = Vec3d.ofBottomCenter(floor(world, boss.home(), boss.home().x + Math.cos(a) * r, boss.home().z + Math.sin(a) * r));
                mob.refreshPositionAndAngles(at.x, at.y, at.z, 0, 0);
                mob.addCommandTag("eightfold_add");
                if (shadow) {
                    List<ServerPlayerEntity> near = players(boss, world);
                    if (!near.isEmpty()) {
                        mob.equipStack(EquipmentSlot.MAINHAND, near.get(0).getMainHandStack().copy());
                        mob.setCustomName(Text.translatable("task.eightfold.shadow_name", near.get(0).getName()));
                    }
                    mob.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
                    var hp = mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
                    if (hp != null) hp.setBaseValue(80);
                    mob.setHealth(80);
                    mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, limit, 0));
                }
                for (EquipmentSlot slot : EquipmentSlot.values()) mob.setEquipmentDropChance(slot, 0);
                mob.setGlowing(true);
                world.spawnEntity(mob);
                alive.add(mob.getUuid());
            }
        }

        @Override
        protected Result step(LordEntity boss, ServerWorld world) {
            for (var it = alive.iterator(); it.hasNext(); ) {
                Entity mob = world.getEntity(it.next());
                if (mob == null || !mob.isAlive()) {
                    it.remove();
                    continue;
                }
                if (march && ticks % 10 == 0 && mob instanceof MobEntity m) {
                    m.setTarget(null);
                    m.getNavigation().startMovingTo(boss, 1.0);
                }
                if (march && mob.getBoundingBox().intersects(boss.getBoundingBox().expand(0.3))) {
                    boss.heal(boss.getMaxHealth() * 0.02f);
                    world.spawnParticles(ParticleTypes.HEART, boss.getX(), boss.getBodyY(1), boss.getZ(), 6, 1, 0.3, 1, 0);
                    mob.discard();
                    it.remove();
                }
            }
            return alive.isEmpty() ? Result.WON : Result.RUNNING;
        }

        @Override
        public float progress() {
            return 1f - (float) alive.size() / count;
        }

        @Override
        public void end(LordEntity boss, ServerWorld world) {
            for (UUID id : alive) {
                Entity mob = world.getEntity(id);
                if (mob != null) mob.discard();
            }
            alive.clear();
            super.end(boss, world);
        }
    }

    /** The two gates of every Lord, in roster order. */
    public static BossTask create(int lord, int gate) {
        Block gold = Blocks.OCHRE_FROGLIGHT, rot = Blocks.VERDANT_FROGLIGHT, cyan = Blocks.CYAN_STAINED_GLASS,
                yellow = Blocks.YELLOW_STAINED_GLASS, white = Blocks.WHITE_STAINED_GLASS, ice = Blocks.LIGHT_BLUE_STAINED_GLASS,
                rift = Blocks.PURPLE_STAINED_GLASS, red = Blocks.RED_STAINED_GLASS;
        Block[] none = {};
        boolean first = gate == 0;
        return switch (lord) {
            case 0 -> first
                    ? new Break("golden_bulb", 40, new Block[]{gold}, new Block[]{rot, rot, rot, rot}, 7, 1, false, false, false)
                    : new Adds("brood", 45, EntityType.CAVE_SPIDER, 4, false, false);
            case 1 -> first
                    ? new Shelter("gale", 3, true)
                    : new Break("anchors", 50, new Block[]{Blocks.SEA_LANTERN, Blocks.SEA_LANTERN, Blocks.SEA_LANTERN}, none, 8, 2, false, false, false);
            case 2 -> first
                    ? new Break("magma_cores", 40, new Block[]{Blocks.SHROOMLIGHT, Blocks.SHROOMLIGHT, Blocks.SHROOMLIGHT}, none, 8, 1, false, false, false)
                    : new Shelter("eruption", 2, false);
            case 3 -> first
                    ? new Break("pylons", 45, new Block[]{cyan, yellow, white}, none, 7, 2, true, false, false)
                    : new Zone("ground_charge", 5, true, 0);
            case 4 -> first
                    ? new Break("heart_prism", 40, new Block[]{ice}, new Block[]{ice, ice, ice, ice, ice}, 7, 1, false, false, true)
                    : new Zone("blizzard", 8, false, 0.018);
            case 5 -> first
                    ? new Break("rift_nodes", 45, new Block[]{rift, rift, rift}, none, 9, 1, false, false, false)
                    : new Adds("shadow", 60, EntityType.ZOMBIE, 1, false, true);
            case 6 -> first
                    ? new Adds("scarabs", 45, EntityType.SILVERFISH, 6, true, false)
                    : new Break("sand_locks", 50, new Block[]{Blocks.SAND, Blocks.SAND, Blocks.SAND, Blocks.SAND}, none, 9, 0, false, false, false);
            case 7 -> first
                    ? new Break("halo_red", 40, new Block[]{red, red}, new Block[]{cyan, cyan, white, white}, 8, 2, false, false, false)
                    : new Zone("eclipse_light", 8, false, 0.022);
            default -> first
                    ? new Break("harpoons", 45, new Block[]{cyan, cyan, cyan}, none, 9, 1, false, false, false)
                    : new Break("burrow", 40, new Block[]{Blocks.SAND, Blocks.SAND, Blocks.SAND, Blocks.SAND}, none, 6, 0, false, true, false);
        };
    }
}
