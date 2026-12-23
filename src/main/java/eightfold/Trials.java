package eightfold;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/** Timed waves: spire floors, cursed chests, wardens, shrine ambushes and the vault collapse. */
public final class Trials {
    private static final class Wave {
        ServerWorld world;
        BlockPos pos;
        final List<UUID> mobs = new ArrayList<>();
        Runnable onClear;
        long deadline;
    }

    private static final class Collapse {
        ServerWorld world;
        BlockPos base;
        int ticks, layer;
    }

    private static final List<Wave> WAVES = new ArrayList<>();
    private static final List<Collapse> COLLAPSES = new ArrayList<>();

    private Trials() {}

    public static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            WAVES.clear();
            COLLAPSES.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickCollapses();
            if (server.getTicks() % 10 != 0 || WAVES.isEmpty()) return;
            List<Runnable> cleared = new ArrayList<>();
            for (Iterator<Wave> it = WAVES.iterator(); it.hasNext(); ) {
                Wave wave = it.next();
                boolean watched = wave.world.getPlayers().stream()
                        .anyMatch(p -> p.isAlive() && p.squaredDistanceTo(wave.pos.toCenterPos()) < 48 * 48);
                boolean failed = !watched || wave.deadline > 0 && wave.world.getTime() > wave.deadline;
                wave.mobs.removeIf(id -> {
                    var mob = wave.world.getEntity(id);
                    if (mob == null || !mob.isAlive()) return true;
                    if (failed) mob.discard();
                    return false;
                });
                if (failed) it.remove();
                else if (wave.mobs.isEmpty()) {
                    it.remove();
                    cleared.add(wave.onClear);
                }
            }
            cleared.forEach(Runnable::run);
        });
    }

    private static boolean busy(BlockPos pos) {
        return WAVES.stream().anyMatch(w -> w.pos.equals(pos));
    }

    private static void say(ServerPlayerEntity player, String key, Formatting color) {
        player.sendMessage(Text.translatable(key).formatted(color, Formatting.BOLD), true);
    }

    /** Elemental spiders around a point. Named, so the Haven sweeper and despawning leave them alone. */
    static List<UUID> spawn(ServerWorld world, BlockPos centre, int count, double health, double damage) {
        List<UUID> ids = new ArrayList<>();
        Random random = world.random;
        for (int i = 0; i < count; i++) {
            SpiderEntity spider = (i % 3 == 2 ? EntityType.CAVE_SPIDER : EntityType.SPIDER).create(world);
            if (spider == null) continue;
            double a = Math.PI * 2 * i / count;
            spider.refreshPositionAndAngles(centre.getX() + 0.5 + Math.cos(a) * 3.5, centre.getY(),
                    centre.getZ() + 0.5 + Math.sin(a) * 3.5, random.nextFloat() * 360, 0);
            spider.setCustomName(Text.translatable("entity.eightfold.stalker"));
            spider.setPersistent();
            var hp = spider.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            if (hp != null) hp.setBaseValue(health);
            spider.setHealth(spider.getMaxHealth());
            var atk = spider.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
            if (atk != null) atk.setBaseValue(damage);
            spider.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 600));
            world.spawnEntity(spider);
            world.spawnParticles(ParticleTypes.POOF, spider.getX(), spider.getY() + 0.5, spider.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
            ids.add(spider.getUuid());
        }
        return ids;
    }

    public static void guards(ServerWorld world, BlockPos pos, int count) {
        spawn(world, pos, count, 20, 3);
    }

    static void start(ServerWorld world, BlockPos pos, List<UUID> mobs, int timeLimit, Runnable onClear) {
        Wave wave = new Wave();
        wave.world = world;
        wave.pos = pos.toImmutable();
        wave.mobs.addAll(mobs);
        wave.deadline = timeLimit > 0 ? world.getTime() + timeLimit : 0;
        wave.onClear = onClear;
        WAVES.add(wave);
        world.playSound(null, pos, SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.HOSTILE, 1.4f, 0.9f);
    }

    public static void use(ServerPlayerEntity player, BlockPos pos, int kind) {
        ServerWorld world = player.getServerWorld();
        if (busy(pos)) return;
        if (world.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        // a floor is the slab below the core
        int floorY = pos.getY() - 1;
        switch (kind) {
            case 0 -> {
                say(player, "message.eightfold.wave", Formatting.RED);
                int height = Math.max(0, floorY % Structures.FLOOR_HEIGHT);
                start(world, pos, spawn(world, pos, 4 + world.random.nextInt(3), 22 + height, 4), 0, () -> {
                    breakSeals(world, pos);
                    world.breakBlock(pos, false);
                    say(player, "message.eightfold.floor_clear", Formatting.GREEN);
                    Progress.addXp(player, 40);
                });
            }
            case 1 -> {
                say(player, "message.eightfold.cursed", Formatting.DARK_PURPLE);
                start(world, pos, spawn(world, pos.south(3), 6, 18, 5), 300, () -> {
                    world.breakBlock(pos, false);
                    loot(world, pos, 2);
                });
            }
            case 2 -> {
                say(player, "message.eightfold.warden", Formatting.DARK_RED);
                List<UUID> mobs = spawn(world, pos, 1, 140, 9);
                mobs.addAll(spawn(world, pos, 3, 24, 4));
                var warden = world.getEntity(mobs.get(0));
                if (warden != null) warden.setCustomName(Text.translatable("entity.eightfold.tower_warden"));
                start(world, pos, mobs, 0, () -> {
                    breakSeals(world, pos);
                    world.breakBlock(pos, false);
                    loot(world, pos, 1);
                    Progress.addXp(player, 150);
                });
            }
            case 3 -> {
                world.breakBlock(pos, false);
                loot(world, pos, 4);
                Collapse collapse = new Collapse();
                collapse.world = world;
                collapse.base = pos.add(0, -(Structures.FLOORS * Structures.FLOOR_HEIGHT + 1), 3);
                collapse.layer = Structures.FLOORS * Structures.FLOOR_HEIGHT + 3;
                COLLAPSES.add(collapse);
                say(player, "message.eightfold.collapse", Formatting.RED);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 400));
            }
            default -> { }
        }
    }

    private static void breakSeals(ServerWorld world, BlockPos core) {
        for (BlockPos p : BlockPos.iterate(core.add(-6, 4, -6), core.add(6, 6, 6))) {
            if (world.getBlockState(p).isOf(ModBlocks.SILK_SEAL)) {
                world.breakBlock(p, false);
                Build.set(world, p, Blocks.LADDER.getDefaultState().with(net.minecraft.block.LadderBlock.FACING,
                        p.getX() < core.getX() ? net.minecraft.util.math.Direction.EAST : net.minecraft.util.math.Direction.WEST));
            }
        }
    }

    private static void drop(ServerWorld world, BlockPos pos, ItemStack stack) {
        net.minecraft.block.Block.dropStack(world, pos, stack);
    }

    public static void loot(ServerWorld world, BlockPos pos, int rolls) {
        Random random = world.random;
        for (int i = 0; i < rolls; i++) {
            drop(world, pos, Rarity.roll(new ItemStack(ModItems.ARTIFACTS.get(random.nextInt(ModItems.ARTIFACTS.size()))), random, 0));
            drop(world, pos, new ItemStack(ModItems.SILK_ECHO, 6 + random.nextInt(8)));
            drop(world, pos, new ItemStack(ModItems.ARTIFACT_DUST, 2 + random.nextInt(4)));
            if (random.nextInt(2) == 0) drop(world, pos, new ItemStack(ModItems.HEART_SHARD));
            if (random.nextInt(3) == 0) drop(world, pos, new ItemStack(ModItems.GEMS.get(random.nextInt(ModItems.GEMS.size()))));
        }
    }

    /** Fifteen seconds, from the roof down. */
    private static void tickCollapses() {
        for (Iterator<Collapse> it = COLLAPSES.iterator(); it.hasNext(); ) {
            Collapse c = it.next();
            if (c.ticks++ % 8 != 0) continue;
            if (c.layer < 1) {
                it.remove();
                continue;
            }
            for (int x = -8; x <= 8; x++) {
                for (int z = -8; z <= 8; z++) {
                    BlockPos p = c.base.add(x, c.layer, z);
                    var state = c.world.getBlockState(p);
                    if (state.isAir() || x * x + z * z > 64) continue;
                    if (c.world.random.nextInt(14) == 0) {
                        c.world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, state),
                                p.getX(), p.getY(), p.getZ(), 12, 0.4, 0.4, 0.4, 0.1);
                    }
                    Build.set(c.world, p, Blocks.AIR);
                }
            }
            c.world.playSound(null, c.base.up(c.layer), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.BLOCKS, 0.8f, 0.6f);
            c.layer--;
        }
    }

    /** First use springs an ambush; once cleared the shrine is a fast-travel point. */
    public static void wayshrine(ServerPlayerEntity player, BlockPos pos) {
        ServerWorld world = player.getServerWorld();
        RealmState realm = RealmState.of(player.getServer());
        if (realm.shrines.contains(pos.asLong())) {
            List<Long> list = new ArrayList<>(realm.shrines);
            int next = list.indexOf(pos.asLong()) + 1;
            BlockPos to = player.isSneaking() || next >= list.size()
                    ? WorldDirector.haven(player.getServer()) : BlockPos.fromLong(list.get(next));
            player.teleport(player.getServer().getOverworld(), to.getX() + 0.5, to.getY() + 2,
                    to.getZ() + 2.5, player.getYaw(), 0);
            world.playSound(null, pos, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.BLOCKS, 1f, 1.2f);
            return;
        }
        if (busy(pos) || world.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        say(player, "message.eightfold.ambush", Formatting.RED);
        start(world, pos, spawn(world, pos, 3, 26, 4), 0, () -> {
            realm.shrines.add(pos.asLong());
            realm.markDirty();
            Fx.helix(world, pos.toBottomCenterPos().add(0, 1, 0), Element.SILK);
            say(player, "message.eightfold.shrine", Formatting.AQUA);
            Progress.addXp(player, 60);
        });
    }
}
