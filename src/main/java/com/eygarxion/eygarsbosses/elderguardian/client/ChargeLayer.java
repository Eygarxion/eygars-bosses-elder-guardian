package com.eygarxion.eygarsbosses.elderguardian.client;

import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.ElderGuardian;

import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Energy running through the body while the beam or the ultimate is being charged. */
final class ChargeLayer extends GeoRenderLayer<GuardianAnimatable> {
    private final GuardianRenderer owner;

    ChargeLayer(GuardianRenderer owner) {
        super(owner);
        this.owner = owner;
    }

    static float heat(ElderGuardian e, float pt) {
        float c = Mth.clamp(e.getEntityData().get(GuardianData.CHARGE), 0f, 1f);
        // Slow and uneven at first, a fast flicker when it is about to go off.
        float beat = Mth.sin((e.tickCount + pt) * (0.35f + 0.9f * c));
        return c * (0.82f + 0.18f * beat);
    }

    @Override
    public void render(
            PoseStack ps,
            GuardianAnimatable a,
            BakedGeoModel model,
            RenderType type,
            MultiBufferSource buf,
            VertexConsumer vc,
            float pt,
            int light,
            int overlay) {
        ElderGuardian e = owner.getCurrentEntity();
        if (e == null || e.deathTime > 0 || e.isInvisible()) return;
        float h = heat(e, pt);
        if (h < 0.03f) return;
        int r = (int) (255 * h), g = (int) (255 * h * (0.72f + 0.28f * h));
        int b = (int) (255 * h * (0.35f + 0.65f * h * h));
        getRenderer()
                .reRender(
                        model,
                        ps,
                        buf,
                        a,
                        GlowTypes.CHARGE,
                        buf.getBuffer(GlowTypes.CHARGE),
                        pt,
                        LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY,
                        0xFF000000 | r << 16 | g << 8 | b);
    }
}
