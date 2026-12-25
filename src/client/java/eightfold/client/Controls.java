package eightfold.client;

import eightfold.AbilityPayload;
import eightfold.Abilities;
import eightfold.ArmorSets;
import eightfold.SpiderPartnerEntity;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

/** Burst, stance and flask keys, plus double jump and the War-Mount's web leap. */
public final class Controls {
    private static boolean jumpHeld, airJumped;
    private static int leapCooldown;

    private Controls() {}

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.eightfold." + name, InputUtil.Type.KEYSYM, code, "category.eightfold"));
    }

    public static void init() {
        KeyBinding burst = key("burst", GLFW.GLFW_KEY_V);
        KeyBinding stance = key("stance", GLFW.GLFW_KEY_C);
        KeyBinding flask = key("flask", GLFW.GLFW_KEY_R);
        KeyBinding hook = key("hook", GLFW.GLFW_KEY_Z);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (burst.wasPressed()) send(Abilities.BURST);
            while (stance.wasPressed()) send(Abilities.STANCE);
            while (flask.wasPressed()) send(Abilities.FLASK);
            while (hook.wasPressed()) send(eightfold.Journey.WEB_HOOK);
            var player = client.player;
            if (player == null) return;
            // Frost gift: walk into a wall to climb it
            if (player.horizontalCollision && !player.isSneaking() && client.options.forwardKey.isPressed()
                    && (CharacterScreen.data.number(8) & 1 << eightfold.Journey.FROST) != 0) {
                Vec3d v = player.getVelocity();
                player.setVelocity(v.x, 0.2, v.z);
            }
            if (leapCooldown > 0) leapCooldown--;
            boolean jump = client.options.jumpKey.isPressed() && client.currentScreen == null;
            boolean pressed = jump && !jumpHeld;
            jumpHeld = jump;
            if (player.isOnGround()) airJumped = false;
            if (!pressed) return;
            if (player.getVehicle() instanceof SpiderPartnerEntity mount) {
                if (mount.stage() >= 3 && mount.isOnGround() && leapCooldown == 0) {
                    Vec3d look = player.getRotationVector().multiply(1, 0, 1).normalize();
                    mount.setVelocity(look.x * 1.6, 0.95, look.z * 1.6);
                    leapCooldown = 40;
                    send(Abilities.WEB_LEAP);
                }
            } else if (!player.isOnGround() && !airJumped && !player.getAbilities().flying && !player.isTouchingWater()
                    && ArmorSets.pieces(player, ArmorSets.SKYSTRIDER) >= 4) {
                airJumped = true;
                Vec3d v = player.getVelocity();
                player.setVelocity(v.x, 0.55, v.z);
                send(Abilities.AIR_JUMP);
            }
        });
    }

    private static void send(int kind) {
        if (ClientPlayNetworking.canSend(AbilityPayload.ID)) ClientPlayNetworking.send(new AbilityPayload(kind));
    }
}
