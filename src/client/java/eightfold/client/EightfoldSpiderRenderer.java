package eightfold.client;

import eightfold.Eightfold;
import eightfold.SpiderPartnerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.EyesFeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.SpiderEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

public class EightfoldSpiderRenderer<T extends MobEntity> extends MobEntityRenderer<T, SpiderEntityModel<T>> {
    private final Identifier texture;
    private final float size;

    public EightfoldSpiderRenderer(EntityRendererFactory.Context ctx, String name, float size) {
        super(ctx, new SpiderEntityModel<>(ctx.getPart(EntityModelLayers.SPIDER)), 0.8f * size);
        this.texture = Eightfold.id("textures/entity/" + name + ".png");
        this.size = size;
        RenderLayer eyes = RenderLayer.getEyes(Eightfold.id("textures/entity/" + name + "_eyes.png"));
        addFeature(new EyesFeatureRenderer<T, SpiderEntityModel<T>>(this) {
            @Override
            public RenderLayer getEyesTexture() {
                return eyes;
            }
        });
    }

    public EightfoldSpiderRenderer(EntityRendererFactory.Context ctx, String name, float size, boolean regalia) {
        this(ctx, name, size);
        if (regalia) addFeature(new RegaliaFeature<>(this, name));
    }

    @Override
    public Identifier getTexture(T entity) {
        return texture;
    }

    @Override
    protected void scale(T entity, MatrixStack matrices, float amount) {
        float s = entity instanceof SpiderPartnerEntity partner ? size * partner.stageScale() : size;
        matrices.scale(s, s, s);
    }
}
