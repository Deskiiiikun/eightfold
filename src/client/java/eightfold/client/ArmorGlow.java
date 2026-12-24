package eightfold.client;

import eightfold.ArmorSets;
import eightfold.Eightfold;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.particle.DustParticleEffect;
import org.joml.Vector3f;

/** White set armour lights up: its trim at two pieces, the whole plate and motes at four. */
public class ArmorGlow extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final BipedEntityModel<AbstractClientPlayerEntity> inner = model(0.56f), outer = model(1.06f);

    private ArmorGlow(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
    }

    private static BipedEntityModel<AbstractClientPlayerEntity> model(float dilation) {
        ModelPart root = TexturedModelData.of(BipedEntityModel.getModelData(new Dilation(dilation), 0f), 64, 32).createModel();
        return new BipedEntityModel<>(root);
    }

    public static void init() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer player) helper.register(new ArmorGlow(player));
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world == null || client.isPaused() || client.world.getTime() % 6 != 0) return;
            for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
                if (!(player.getEquippedStack(EquipmentSlot.CHEST).getItem() instanceof ArmorSets.Piece piece)
                        || ArmorSets.pieces(player, piece.set) < 4 || player.isInvisible()) continue;
                int rgb = ArmorSets.COLORS[piece.set];
                Vector3f color = new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
                double a = client.world.getTime() * 0.15;
                client.world.addParticle(new DustParticleEffect(color, 0.7f), player.getX() + Math.cos(a) * 0.7,
                        player.getY() + 0.15 + (client.world.getTime() % 40) / 40.0 * 1.6, player.getZ() + Math.sin(a) * 0.7, 0, 0, 0);
            }
        });
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, AbstractClientPlayerEntity player,
                       float limbAngle, float limbDistance, float tickDelta, float age, float headYaw, float headPitch) {
        if (player.isInvisible()) return;
        for (EquipmentSlot slot : SLOTS) {
            if (!(player.getEquippedStack(slot).getItem() instanceof ArmorSets.Piece piece)) continue;
            int count = ArmorSets.pieces(player, piece.set);
            if (count < 2) continue;
            boolean legs = slot == EquipmentSlot.LEGS;
            BipedEntityModel<AbstractClientPlayerEntity> model = legs ? inner : outer;
            getContextModel().copyBipedStateTo(model);
            model.setVisible(false);
            switch (slot) {
                case HEAD -> model.head.visible = model.hat.visible = true;
                case CHEST -> model.body.visible = model.rightArm.visible = model.leftArm.visible = true;
                case LEGS -> model.body.visible = model.rightLeg.visible = model.leftLeg.visible = true;
                default -> model.rightLeg.visible = model.leftLeg.visible = true;
            }
            String texture = "textures/models/armor/" + ArmorSets.SETS[piece.set] + (count >= 4 ? "_full_" : "_glow_")
                    + (legs ? 2 : 1) + ".png";
            model.render(matrices, consumers.getBuffer(RenderLayer.getEyes(Eightfold.id(texture))), 0xF00000, OverlayTexture.DEFAULT_UV);
        }
    }
}
