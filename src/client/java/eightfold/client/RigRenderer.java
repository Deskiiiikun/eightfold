package eightfold.client;

import eightfold.Eightfold;
import eightfold.LordEntity;
import eightfold.SpiderPartnerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.EyesFeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

/** Rig model plus a second texture for later phases and a full-bright glow layer. */
public class RigRenderer<T extends MobEntity> extends MobEntityRenderer<T, RigModel<T>> {
    private final Identifier base, later;
    private final float size;

    public RigRenderer(EntityRendererFactory.Context ctx, String name, float size) {
        super(ctx, RigModel.load(ctx.getResourceManager(), name), 0.8f * size);
        this.size = size;
        this.base = Eightfold.id("textures/entity/rig/" + name + ".png");
        this.later = Eightfold.id("textures/entity/rig/" + name + "_p2.png");
        RenderLayer glow = RenderLayer.getEyes(Eightfold.id("textures/entity/rig/" + name + "_glow.png"));
        addFeature(new EyesFeatureRenderer<T, RigModel<T>>(this) {
            @Override
            public RenderLayer getEyesTexture() {
                return glow;
            }
        });
    }

    @Override
    public Identifier getTexture(T entity) {
        if (entity instanceof LordEntity lord && lord.phase() >= 2) return later;
        if (entity instanceof SpiderPartnerEntity partner && partner.stage() >= 4) return later;
        return base;
    }

    @Override
    protected float getLyingAngle(T entity) {
        return 180f;
    }

    @Override
    protected void scale(T entity, MatrixStack matrices, float amount) {
        float s = size;
        if (entity instanceof SpiderPartnerEntity partner) s *= partner.stageScale();
        if (entity instanceof LordEntity lord) s *= 1f + 0.1f * (lord.phase() - 1);
        matrices.scale(s, s, s);
    }
}
