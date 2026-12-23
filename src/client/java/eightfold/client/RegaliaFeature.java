package eightfold.client;

import eightfold.Eightfold;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.SpiderEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

/**
 * Each Lord's own silhouette, bolted onto the spider body. Boxes are
 * {x, y, z, width, height, depth, pitch, roll}; y grows downwards and the back sits at y = 11.
 */
public class RegaliaFeature<T extends MobEntity> extends FeatureRenderer<T, SpiderEntityModel<T>> {
    private final ModelPart solid, glow;
    private final Identifier texture, glowTexture;

    public RegaliaFeature(FeatureRendererContext<T, SpiderEntityModel<T>> context, String name) {
        super(context);
        float[][][] shapes = shapes(name);
        solid = build(shapes[0]);
        glow = build(shapes[1]);
        texture = Eightfold.id("textures/entity/regalia/" + name + ".png");
        glowTexture = Eightfold.id("textures/entity/regalia/" + name + "_glow.png");
    }

    private static ModelPart build(float[][] boxes) {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        for (int i = 0; i < boxes.length; i++) {
            float[] b = boxes[i];
            // pivot at the foot of the box so rotations lean it like a horn
            root.addChild("b" + i, ModelPartBuilder.create().uv(0, 0).cuboid(-b[3] / 2, -b[4], -b[5] / 2, b[3], b[4], b[5]),
                    ModelTransform.of(b[0], b[1], b[2], b[6], 0, b[7]));
        }
        return TexturedModelData.of(data, 64, 64).createModel();
    }

    private static float[] box(double x, double y, double z, double w, double h, double d, double pitch, double roll) {
        return new float[]{(float) x, (float) y, (float) z, (float) w, (float) h, (float) d, (float) pitch, (float) roll};
    }

    private static float[][][] shapes(String name) {
        return switch (name) {
            case "forest_fang" -> new float[][][]{{
                    box(-3, 11, 5, 6, 3, 5, 0, 0), box(3, 11, 11, 5, 4, 5, 0, 0), box(0, 11, 9, 2, 7, 2, -0.3, 0),
                    box(-3, 12, -8, 2, 7, 2, 0.4, -0.5), box(3, 12, -8, 2, 7, 2, 0.4, 0.5)},
                    {box(-2, 8, 5, 2, 2, 2, 0, 0), box(4, 7, 12, 2, 2, 2, 0, 0)}};
            case "sky_weaver" -> new float[][][]{{
                    box(-3, 11, -7, 1, 11, 1, 0.3, -0.4), box(3, 11, -7, 1, 11, 1, 0.3, 0.4),
                    box(-6, 12, 7, 1, 10, 6, -0.2, -0.9), box(6, 12, 7, 1, 10, 6, -0.2, 0.9)},
                    {box(-7, 2, -10, 2, 2, 2, 0, 0), box(7, 2, -10, 2, 2, 2, 0, 0)}};
            case "volcano_crusher" -> new float[][][]{{
                    box(-6, 13, 0, 6, 6, 7, 0, -0.3), box(6, 13, 0, 6, 6, 7, 0, 0.3),
                    box(-2.5, 11, 7, 4, 6, 4, 0, -0.15), box(3, 11, 12, 4, 8, 4, -0.2, 0.15), box(0, 12, -9, 9, 3, 3, 0, 0)},
                    {box(-2.9, 5.2, 7, 2, 1, 2, 0, -0.15), box(4, 3.4, 13.4, 2, 1, 2, -0.2, 0.15)}};
            case "storm_runner" -> new float[][][]{{
                    box(0, 11, -1, 1, 6, 3, -0.5, 0), box(0, 11, 5, 1, 9, 3, -0.6, 0), box(0, 11, 10, 1, 8, 3, -0.7, 0),
                    box(0, 11, 14, 1, 6, 3, -0.9, 0)},
                    {box(-3, 12, -10, 1, 6, 1, -0.9, -0.4), box(3, 12, -10, 1, 6, 1, -0.9, 0.4)}};
            case "frost_queen" -> new float[][][]{{
                    box(-4, 11, 8, 3, 12, 3, -0.3, -0.5), box(4, 11, 8, 3, 12, 3, -0.3, 0.5), box(0, 11, 12, 3, 15, 3, -0.6, 0),
                    box(0, 11, 4, 2, 8, 2, -0.2, 0)},
                    {box(0, 11, -8, 2, 7, 2, 0, 0), box(-3, 11, -8, 1.5, 5, 1.5, 0, -0.3), box(3, 11, -8, 1.5, 5, 1.5, 0, 0.3)}};
            case "rift_hunter" -> new float[][][]{{
                    box(-5, 13, -2, 2, 12, 2, 0.5, -0.8), box(5, 13, -2, 2, 12, 2, 0.5, 0.8),
                    box(0, 20, 16, 11, 10, 1, -0.35, 0), box(0, 11, -5, 8, 3, 6, 0, 0)},
                    {box(-12, 6, -8, 1, 6, 1, 1.2, 0), box(12, 6, -8, 1, 6, 1, 1.2, 0)}};
            case "sand_pharaoh" -> new float[][][]{{
                    box(-5, 17, -6, 2, 9, 5, 0, -0.15), box(5, 17, -6, 2, 9, 5, 0, 0.15), box(0, 11, -6, 10, 2, 6, 0, 0),
                    box(0, 12, 16, 3, 9, 3, -0.6, 0), box(0, 5, 20, 3, 8, 3, 0.2, 0), box(0, -2, 18, 2, 6, 2, 0.9, 0)},
                    {box(0, 9, -9.5, 2, 3, 2, 0, 0), box(0, -5, 13.5, 2, 3, 2, 1.4, 0)}};
            case "eclipse_empress" -> new float[][][]{{
                    box(-3, 11, -7, 2, 6, 2, 0, -0.25), box(3, 11, -7, 2, 6, 2, 0, 0.25),
                    box(-6, 12, 10, 2, 13, 2, -0.3, -0.7), box(6, 12, 10, 2, 13, 2, -0.3, 0.7)},
                    {box(0, -6, 3, 14, 2, 1, 0, 0), box(0, 10, 3, 14, 2, 1, 0, 0), box(-8, 8, 3, 2, 14, 1, 0, 0),
                            box(8, 8, 3, 2, 14, 1, 0, 0), box(0, 11, -8, 2, 8, 2, 0, 0)}};
            default -> new float[][][]{{
                    box(0, 12, 16, 3, 9, 3, -0.5, 0), box(0, 5, 20, 3, 9, 3, 0.15, 0), box(0, -3, 19, 3, 7, 3, 0.8, 0),
                    box(-9, 18, -11, 5, 4, 8, 0, 0), box(9, 18, -11, 5, 4, 8, 0, 0)},
                    {box(0, -6, 14, 2, 5, 2, 1.5, 0)}};
        };
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, T entity, float limbAngle,
                       float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
        if (entity.isInvisible()) return;
        solid.render(matrices, consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(texture)), light, OverlayTexture.DEFAULT_UV);
        glow.render(matrices, consumers.getBuffer(RenderLayer.getEyes(glowTexture)), light, OverlayTexture.DEFAULT_UV);
    }
}
