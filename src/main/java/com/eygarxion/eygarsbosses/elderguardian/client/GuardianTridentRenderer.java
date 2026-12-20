package com.eygarxion.eygarsbosses.elderguardian.client;

import com.eygarxion.eygarsbosses.elderguardian.entity.GuardianTrident;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.model.TridentModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class GuardianTridentRenderer extends EntityRenderer<GuardianTrident> {
    static final ResourceLocation TEX =
            ResourceLocation.withDefaultNamespace("textures/entity/trident.png");
    private final TridentModel model;

    public GuardianTridentRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new TridentModel(ctx.bakeLayer(ModelLayers.TRIDENT));
    }

    @Override
    public void render(
            GuardianTrident e,
            float yaw,
            float pt,
            PoseStack ps,
            MultiBufferSource buf,
            int light) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(Mth.lerp(pt, e.yRotO, e.getYRot()) - 90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(pt, e.xRotO, e.getXRot()) + 90.0F));
        VertexConsumer vc =
                ItemRenderer.getFoilBufferDirect(buf, this.model.renderType(TEX), false, true);
        this.model.renderToBuffer(ps, vc, 0xF000F0, OverlayTexture.NO_OVERLAY);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(GuardianTrident e) {
        return TEX;
    }
}
