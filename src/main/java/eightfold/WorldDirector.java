package eightfold;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;

import java.util.List;

/**
 * Places the realm's structures the first time a player comes near them. Positions are derived from the
 * world seed, so Elder Orin can point to a Lord's territory before it exists.
 */
public final class WorldDirector {
    private static final int CELL = 192;
    public static final int HAVEN_RADIUS = 34;

    private WorldDirector() {}

    public static BlockPos havenColumn(ServerWorld world) {
        Random random = Random.create(world.getSeed() ^ 0x8F01DL);
        double a = random.nextDouble() * Math.PI * 2;
        double d = 150 + random.nextDouble() * 150;
        return new BlockPos((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d));
    }

    /** Lords 0..6 sit on a widening spiral around the Haven. */
    public static BlockPos territoryColumn(ServerWorld world, int lord) {
        BlockPos haven = havenColumn(world);
        double a = Random.create(world.getSeed() ^ 0x10D5L).nextDouble() * Math.PI * 2 + lord * 2.4;
        double d = 380 + lord * 170;
        return haven.add((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d));
    }

    public static BlockPos haven(MinecraftServer server) {
        ServerWorld world = server.getOverworld();
        RealmState realm = RealmState.of(server);
        if (realm.haven == null) {
            BlockPos column = havenColumn(world);
            BlockPos floor = Build.ground(world, column.getX(), column.getZ());
            Haven.build(world, floor);
            realm.haven = floor;
            realm.markDirty();
        }
        return realm.haven;
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 40 == 7) explore(server);
            if (server.getTicks() % 20 == 3) protectHaven(server);
            if (server.getTicks() % 200 == 11) trophies(server);
        });

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) -> {
            if (player.isCreative() || !(world instanceof ServerWorld server)
                    || server != server.getServer().getOverworld()) return true;
            BlockPos haven = RealmState.of(server.getServer()).haven;
            return haven == null || Math.abs(pos.getX() - haven.getX()) > 20 || Math.abs(pos.getZ() - haven.getZ()) > 20
                    || pos.getY() < haven.getY() - 4;
        });

        // The Ninth rises when the Ender Dragon falls.
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof EnderDragonEntity) || !(entity.getWorld() instanceof ServerWorld end)) return;
            LordEntity ninth = ModEntities.HOLLOW_SCORPION.create(end);
            if (ninth == null) return;
            ninth.refreshPositionAndAngles(0.5, 90, 0.5, 0, 0);
            end.spawnEntity(ninth);
            end.getPlayers().forEach(p -> p.sendMessage(
                    Text.translatable("message.eightfold.ninth").formatted(Formatting.DARK_PURPLE, Formatting.BOLD), false));
        });
    }

    private static void explore(MinecraftServer server) {
        ServerWorld world = server.getOverworld();
        RealmState realm = RealmState.of(server);
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator()) continue;
            BlockPos at = player.getBlockPos();

            for (int lord = 0; lord < Lords.EMPRESS; lord++) {
                BlockPos column = territoryColumn(world, lord);
                if (near(at, column, 112) && realm.built.add("lord" + lord)) {
                    Structures.territory(world, Build.ground(world, column.getX(), column.getZ()), lord);
                    realm.markDirty();
                    player.sendMessage(Text.translatable("message.eightfold.territory",
                            Text.translatable("entity.eightfold." + Lords.NAMES[lord])).formatted(Formatting.GOLD), false);
                    return; // one big build per pass
                }
            }

            int cx = Math.floorDiv(at.getX(), CELL), cz = Math.floorDiv(at.getZ(), CELL);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (site(world, realm, at, cx + dx, cz + dz)) return;
                }
            }
        }
    }

    /** Each cell holds at most one of: Silk Spire (1 in 5), Wayshrine (1 in 4) or Brood Nest. */
    private static boolean site(ServerWorld world, RealmState realm, BlockPos at, int cx, int cz) {
        Random random = Random.create(world.getSeed() + cx * 341873128712L + cz * 132897987541L);
        int roll = random.nextInt(20);
        BlockPos column = new BlockPos(cx * CELL + 40 + random.nextInt(CELL - 80), 0,
                cz * CELL + 40 + random.nextInt(CELL - 80));
        String key = "cell" + cx + "," + cz;
        if (roll >= 13 || !near(at, column, 112) || realm.built.contains(key)) return false;
        realm.built.add(key);
        realm.markDirty();
        // keep clear of the Haven, the territories and anywhere players have already settled
        if (near(havenColumn(world), column, 90)) return false;
        for (int lord = 0; lord < Lords.EMPRESS; lord++) {
            if (near(territoryColumn(world, lord), column, 90)) return false;
        }
        BlockPos ground = Build.ground(world, column.getX(), column.getZ());
        if (world.getChunk(ground).getInhabitedTime() > 2400) return false;
        if (roll < 4) Structures.spire(world, ground, random.nextInt(4));
        else if (roll < 9) Structures.wayshrine(world, ground);
        else Structures.nest(world, ground);
        return true;
    }

    private static boolean near(BlockPos a, BlockPos b, int range) {
        long dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz <= (long) range * range;
    }

    private static void protectHaven(MinecraftServer server) {
        BlockPos haven = RealmState.of(server).haven;
        ServerWorld world = server.getOverworld();
        if (haven == null || world.getPlayers().stream().noneMatch(p -> near(p.getBlockPos(), haven, 96))) return;
        world.getEntitiesByClass(HostileEntity.class, new Box(haven).expand(HAVEN_RADIUS),
                e -> !(e instanceof LordEntity) && !e.hasCustomName()).forEach(HostileEntity::discard);
    }

    private static void trophies(MinecraftServer server) {
        int trophies = RealmState.of(server).trophies;
        if (trophies == 0) return;
        List<RegistryEntry<StatusEffect>> passives = List.of(StatusEffects.SPEED, StatusEffects.JUMP_BOOST,
                StatusEffects.FIRE_RESISTANCE, StatusEffects.HASTE, StatusEffects.WATER_BREATHING,
                StatusEffects.NIGHT_VISION, StatusEffects.STRENGTH, StatusEffects.RESISTANCE, StatusEffects.LUCK);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            for (int i = 0; i < passives.size(); i++) {
                if ((trophies & 1 << i) != 0) {
                    player.addStatusEffect(new StatusEffectInstance(passives.get(i), 500, 0, true, false, true));
                }
            }
        }
    }
}
