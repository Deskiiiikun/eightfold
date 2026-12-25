package eightfold;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The Shifting Halls: a shuffled 5x5 grid of rooms, with boons that last one run. */
public final class Halls {
    public static final RegistryKey<World> KEY = RegistryKey.of(RegistryKeys.WORLD, Eightfold.id("shifting_halls"));
    private static final int SIZE = 21, GRID = 5, HEIGHT = 9;
    private static final int ARENA = 0, BRIDGE = 1, LIBRARY = 2, CRYSTAL = 3, PARKOUR = 4, BOSS = 5;
    private static final String[] BOONS = {"twin_echo", "sky_executioner", "explosive_sip", "rift_magnet",
            "iron_web", "blood_silk", "swift_thread", "overcharge"};

    public static final String FRAIL = "curse_frail";
    private static final String[] CURSES = {FRAIL, "curse_frenzy", "curse_hunger"};
    private static final int COLLAPSE = 12 * 60 * 20;
    private static final Map<UUID, Long> ENTERED = new HashMap<>();
    private static final Map<UUID, Set<String>> TAKEN = new HashMap<>();
    private static final Set<BlockPos> CLEARED = new HashSet<>();
    private static final Set<BlockPos> CLAIMED = new HashSet<>();
    private static final Set<BlockPos> BOSSES = new HashSet<>();

    private Halls() {}

    public static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            TAKEN.clear();
            CLEARED.clear();
            CLAIMED.clear();
            BOSSES.clear();
            ENTERED.clear();
        });
        // boons vanish on leaving or dying
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 9 || TAKEN.isEmpty() && ENTERED.isEmpty()) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (player.getWorld().getRegistryKey() != KEY || !player.isAlive()) {
                    if (TAKEN.remove(player.getUuid()) != null) Progress.refresh(player);
                    ENTERED.remove(player.getUuid());
                    continue;
                }
                Long entered = ENTERED.get(player.getUuid());
                if (entered != null && player.getWorld().getTime() - entered > COLLAPSE) {
                    player.damage(player.getDamageSources().magic(), 2f);
                    player.sendMessage(Text.translatable("message.eightfold.collapse").formatted(Formatting.RED), true);
                }
                if (boon(player, "curse_frenzy")) {
                    for (var mob : player.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.HostileEntity.class,
                            player.getBoundingBox().expand(16), e -> true)) {
                        mob.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.SPEED, 40, 0));
                    }
                }
                if (boon(player, "curse_hunger")) {
                    player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.HUNGER, 40, 0));
                }
            }
        });
    }

    public static boolean boon(ServerPlayerEntity player, String name) {
        Set<String> boons = TAKEN.get(player.getUuid());
        return boons != null && boons.contains(name);
    }

    private static int curses(ServerPlayerEntity player) {
        int count = 0;
        for (String curse : CURSES) if (boon(player, curse)) count++;
        return count;
    }

    public static void enter(ServerPlayerEntity player) {
        ServerWorld halls = player.getServer().getWorld(KEY);
        if (halls == null) return;
        RealmState realm = RealmState.of(player.getServer());
        int run = ++realm.halls;
        realm.markDirty();
        BlockPos origin = new BlockPos(run * 512, 64, 0);
        Random random = halls.random;

        List<Integer> rooms = new ArrayList<>();
        for (int i = 0; i < GRID * GRID - 2; i++) rooms.add(i % 5);
        Collections.shuffle(rooms, new java.util.Random(random.nextLong()));
        int next = 0;
        for (int gx = 0; gx < GRID; gx++) {
            for (int gz = 0; gz < GRID; gz++) {
                int type = gx == 0 && gz == 0 ? -1 : gx == GRID - 1 && gz == GRID - 1 ? BOSS : rooms.get(next++);
                room(halls, origin.add(gx * SIZE, 0, gz * SIZE), type, gx, gz, random);
                if (type == BOSS) BOSSES.add(origin.add(gx * SIZE + SIZE / 2, 1, gz * SIZE + SIZE / 2));
            }
        }
        TAKEN.remove(player.getUuid());
        player.teleport(halls, origin.getX() + SIZE / 2.0, origin.getY() + 1, origin.getZ() + SIZE / 2.0, -45, 0);
        ENTERED.put(player.getUuid(), player.getServerWorld().getTime());
        player.sendMessage(Text.translatable("message.eightfold.halls").formatted(Formatting.DARK_PURPLE, Formatting.BOLD), true);
        halls.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_END_PORTAL_SPAWN, SoundCategory.AMBIENT, 0.5f, 1.5f);
    }

    private static void room(ServerWorld world, BlockPos o, int type, int gx, int gz, Random random) {
        Block wall = type == BOSS ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.DEEPSLATE_BRICKS;
        Block floor = type == BOSS ? Blocks.GILDED_BLACKSTONE : Blocks.DEEPSLATE_TILES;
        int mid = SIZE / 2;
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                boolean edge = x == 0 || z == 0 || x == SIZE - 1 || z == SIZE - 1;
                Build.set(world, o.add(x, 0, z), floor);
                Build.set(world, o.add(x, HEIGHT, z), (x % 5 == 2 && z % 5 == 2) ? Blocks.SHROOMLIGHT : wall);
                for (int y = 1; y < HEIGHT; y++) {
                    if (!edge) continue;
                    boolean door = y <= 4 && (Math.abs(x - mid) <= 1 && (z == 0 && gz > 0 || z == SIZE - 1 && gz < GRID - 1)
                            || Math.abs(z - mid) <= 1 && (x == 0 && gx > 0 || x == SIZE - 1 && gx < GRID - 1));
                    if (!door) Build.set(world, o.add(x, y, z), wall);
                }
            }
        }
        if (type == BRIDGE || type == PARKOUR) {
            // a pit with a safe rim around the doors
            for (int x = 3; x < SIZE - 3; x++) {
                for (int z = 3; z < SIZE - 3; z++) {
                    Build.set(world, o.add(x, 0, z), Blocks.AIR);
                    Build.set(world, o.add(x, -3, z), Blocks.MAGMA_BLOCK);
                }
            }
            if (type == BRIDGE) {
                for (int i = 3; i < SIZE - 3; i++) {
                    Build.set(world, o.add(i, 0, mid), floor);
                    Build.set(world, o.add(mid, 0, i), floor);
                }
            } else {
                for (int x = 4; x < SIZE - 3; x += 3) {
                    for (int z = 4; z < SIZE - 3; z += 3) Build.set(world, o.add(x, 0, z), Blocks.POLISHED_DEEPSLATE);
                }
                Build.fill(world, o, mid - 1, 0, mid - 1, mid + 1, 0, mid + 1, floor);
            }
        } else if (type == LIBRARY) {
            for (int x = 3; x <= SIZE - 4; x += 3) {
                if (Math.abs(x - mid) < 2) continue;
                Build.fill(world, o, x, 1, 3, x, 4, 7, Blocks.BOOKSHELF);
                Build.fill(world, o, x, 1, 13, x, 4, 17, Blocks.BOOKSHELF);
            }
            // the secret nook: a cracked wall only a Stalker spider can tear down
            Build.fill(world, o, 1, 1, 1, 4, 4, 4, Blocks.DEEPSLATE_BRICKS);
            Build.fill(world, o, 1, 1, 1, 3, 3, 3, Blocks.AIR);
            Build.fill(world, o, 4, 1, 2, 4, 2, 2, Blocks.CRACKED_DEEPSLATE_BRICKS);
            Build.set(world, o.add(1, 1, 1), ModBlocks.TRIAL_CORE.getDefaultState().with(ModBlocks.KIND, 1));
        } else if (type == CRYSTAL) {
            for (int i = 0; i < 18; i++) {
                int x = 2 + random.nextInt(SIZE - 4), z = 2 + random.nextInt(SIZE - 4);
                if (Math.abs(x - mid) < 3 || Math.abs(z - mid) < 3) continue;
                int h = 1 + random.nextInt(4);
                for (int y = 1; y <= h; y++) Build.set(world, o.add(x, y, z), y == h ? Blocks.SEA_LANTERN : Blocks.AMETHYST_BLOCK);
            }
        } else if (type == ARENA || type == BOSS) {
            for (int x : new int[]{5, SIZE - 6}) {
                for (int z : new int[]{5, SIZE - 6}) Build.fill(world, o, x, 1, z, x, 4, z, Blocks.CHISELED_DEEPSLATE);
            }
        }
        if (type >= 0) Build.set(world, o.add(mid, 1, mid), ModBlocks.HALLS_ALTAR);
    }

    public static void altar(ServerPlayerEntity player, BlockPos pos) {
        ServerWorld world = player.getServerWorld();
        BlockPos key = pos.toImmutable();
        if (!CLEARED.contains(key)) {
            boolean boss = BOSSES.contains(key);
            List<UUID> mobs = Trials.spawn(world, pos, boss ? 1 : 4 + world.random.nextInt(3), boss ? 320 : 26, boss ? 12 : 5);
            if (boss) {
                mobs.addAll(Trials.spawn(world, pos, 4, 30, 5));
                var warden = world.getEntity(mobs.get(0));
                if (warden != null) warden.setCustomName(Text.translatable("entity.eightfold.halls_keeper"));
            }
            CLEARED.add(key);
            Trials.start(world, key, mobs, 0, () -> {
                if (boss) {
                    Trials.loot(world, key.up(), 6);
                    world.spawnEntity(new net.minecraft.entity.ItemEntity(world, key.getX() + 0.5, key.getY() + 1.5,
                            key.getZ() + 0.5, new ItemStack(ModItems.CHAOS_COCOON, 2)));
                    Progress.addXp(player, 500);
                }
                Progress.addXp(player, 60);
                Journey.addEchoes(player, (boss ? 25 : 3) * (2 + curses(player)) / 2);
                player.sendMessage(Text.translatable("message.eightfold.floor_clear").formatted(Formatting.GREEN), true);
            });
            return;
        }
        Dialogue.Menu menu = new Dialogue.Menu(Text.translatable("block.eightfold.halls_altar"),
                Text.translatable("boon.eightfold.choose"));
        if (!CLAIMED.contains(key)) {
            List<String> pool = new ArrayList<>(List.of(BOONS));
            pool.removeAll(TAKEN.getOrDefault(player.getUuid(), Set.of()));
            Collections.shuffle(pool, new java.util.Random(key.asLong() ^ player.getUuid().getLeastSignificantBits()));
            for (String boon : pool.subList(0, Math.min(3, pool.size()))) {
                menu.add(Text.translatable("boon.eightfold." + boon), Items.STRING, () -> {
                    if (!CLAIMED.add(key)) return;
                    TAKEN.computeIfAbsent(player.getUuid(), id -> new HashSet<>()).add(boon);
                    Fx.helix(world, player.getPos(), Element.SILK);
                    Progress.refresh(player);
                });
            }
        }
        for (String curse : CURSES) {
            if (boon(player, curse)) continue;
            menu.add(Text.translatable("boon.eightfold." + curse), Items.WITHER_SKELETON_SKULL, () -> {
                TAKEN.computeIfAbsent(player.getUuid(), id -> new HashSet<>()).add(curse);
                Progress.refresh(player);
            });
            break;
        }
        menu.add(Text.translatable("boon.eightfold.leave"), Items.ENDER_PEARL, () -> leave(player));
        Dialogue.open(player, menu);
    }

    public static void leave(ServerPlayerEntity player) {
        TAKEN.remove(player.getUuid());
        BlockPos haven = WorldDirector.haven(player.getServer());
        player.teleport(player.getServer().getOverworld(), haven.getX() + 0.5, haven.getY() + 1, haven.getZ() + 8.5, 180, 0);
    }

    /** The floating obsidian-and-gold arena where the Eclipse Empress waits. */
    public static void sanctuary(ServerPlayerEntity player) {
        ServerWorld halls = player.getServer().getWorld(KEY);
        if (halls == null) return;
        BlockPos c = new BlockPos(0, 100, -4096);
        RealmState realm = RealmState.of(player.getServer());
        if (realm.built.add("sanctuary")) {
            realm.markDirty();
            int r = 28;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    if (d > r + 0.5) continue;
                    boolean gold = Math.abs(d - 10) < 0.6 || Math.abs(d - 20) < 0.6 || d > r - 1
                            || (Math.abs(x) == Math.abs(z) && d < 20);
                    Build.set(halls, c.add(x, 0, z), gold ? Blocks.GOLD_BLOCK : Blocks.OBSIDIAN);
                    if (d < r - 4) Build.set(halls, c.add(x, -1 - (int) ((r - d) / 6), z), Blocks.CRYING_OBSIDIAN);
                }
            }
            for (int i = 0; i < 12; i++) {
                double a = Math.PI * 2 * i / 12;
                BlockPos p = c.add((int) Math.round(Math.cos(a) * 25), 0, (int) Math.round(Math.sin(a) * 25));
                Build.fill(halls, p, 0, 1, 0, 0, 7, 0, Blocks.OBSIDIAN);
                Build.set(halls, p.up(8), Blocks.SEA_LANTERN);
            }
            Build.set(halls, c.up(), ModBlocks.SEAL_PEDESTAL.getDefaultState().with(ModBlocks.LORD, Lords.EMPRESS));
        }
        if (player.getInventory().count(ModItems.ECLIPSE_KEY) == 0) {
            player.getInventory().offerOrDrop(new ItemStack(ModItems.ECLIPSE_KEY));
        }
        player.teleport(halls, c.getX() + 0.5, c.getY() + 1, c.getZ() + 18.5, 180, 0);
    }
}
