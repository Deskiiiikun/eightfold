package eightfold.client;

import eightfold.Eightfold;
import eightfold.HavenNpcEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;

public class HavenNpcRenderer extends MobEntityRenderer<HavenNpcEntity, BipedEntityModel<HavenNpcEntity>> {
    public HavenNpcRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public Identifier getTexture(HavenNpcEntity entity) {
        return Eightfold.id("textures/entity/npc_" + HavenNpcEntity.ROLES[entity.role()] + ".png");
    }
}
