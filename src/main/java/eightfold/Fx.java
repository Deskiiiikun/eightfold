package eightfold;

import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** Server-side particle shapes used by skills and reactions. */
public final class Fx {
    private Fx() {}

    public static ParticleEffect dust(Element element, float size) {
        Vector3f color = switch (element) {
            case SILK -> new Vector3f(0.45f, 1f, 0.9f);
            case POISON -> new Vector3f(0.55f, 0.9f, 0.15f);
            case FIRE -> new Vector3f(1f, 0.45f, 0.05f);
            case FROST -> new Vector3f(0.45f, 0.8f, 1f);
            case LIGHTNING -> new Vector3f(1f, 0.92f, 0.25f);
            case SHADOW -> new Vector3f(0.6f, 0.2f, 0.95f);
        };
        return new DustParticleEffect(color, size);
    }

    private static void one(ServerWorld world, ParticleEffect effect, double x, double y, double z) {
        world.spawnParticles(effect, x, y, z, 1, 0, 0, 0, 0);
    }

    /** A crescent in front of the player, like the trail of a swing. */
    public static void slash(ServerPlayerEntity player, Element element, double radius) {
        ServerWorld world = player.getServerWorld();
        double yaw = Math.toRadians(player.getYaw() + 90);
        for (int i = -18; i <= 18; i++) {
            double a = yaw + i * 0.07;
            double y = player.getY() + 1.1 + i * 0.022;
            for (double r = radius - 0.5; r <= radius; r += 0.25) {
                one(world, dust(element, r > radius - 0.3 ? 1.4f : 0.8f),
                        player.getX() + Math.cos(a) * r, y, player.getZ() + Math.sin(a) * r);
            }
        }
        one(world, ParticleTypes.SWEEP_ATTACK, player.getX() + Math.cos(yaw) * 1.5,
                player.getY() + 1.1, player.getZ() + Math.sin(yaw) * 1.5);
    }

    /** Two strands spiralling up around a point. */
    public static void helix(ServerWorld world, Vec3d base, Element element) {
        for (int i = 0; i < 40; i++) {
            double a = i * 0.45;
            double y = base.y + i * 0.055;
            one(world, dust(element, 1.1f), base.x + Math.cos(a) * 0.9, y, base.z + Math.sin(a) * 0.9);
            one(world, element.particle, base.x - Math.cos(a) * 0.9, y, base.z - Math.sin(a) * 0.9);
        }
    }

    /** An expanding double ring on the ground. */
    public static void shockwave(ServerWorld world, Vec3d centre, Element element, double radius) {
        for (int i = 0; i < 64; i++) {
            double a = Math.PI * 2 * i / 64;
            one(world, dust(element, 1.6f), centre.x + Math.cos(a) * radius, centre.y + 0.15, centre.z + Math.sin(a) * radius);
            one(world, dust(element, 1.0f), centre.x + Math.cos(a) * radius * 0.6, centre.y + 0.4, centre.z + Math.sin(a) * radius * 0.6);
        }
    }

    public static void burst(ServerWorld world, Vec3d at, Element first, Element second) {
        world.spawnParticles(dust(first, 1.8f), at.x, at.y, at.z, 35, 0.6, 0.6, 0.6, 0);
        world.spawnParticles(dust(second, 1.8f), at.x, at.y, at.z, 35, 0.6, 0.6, 0.6, 0);
        world.spawnParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }
}
