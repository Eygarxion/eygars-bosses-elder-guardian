package com.eygarxion.eygarsbosses.elderguardian.client;

import com.eygarxion.eygarsbosses.elderguardian.EygarsElderGuardian;
import com.eygarxion.eygarsbosses.elderguardian.entity.GuardianTrident;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import software.bernie.geckolib.cache.texture.AutoGlowingTexture;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class GuardianTridentRenderer extends GeoEntityRenderer<GuardianTrident> {
    // almost five blocks from the points to the butt, a vanilla trident has two
    private static final float SCALE = 0.7f;

    /** Model units from the middle of the shaft to where the entity is. */
    private static final float GRIP = 49;

    private static final class Model extends GeoModel<GuardianTrident> {
        static final ResourceLocation GEO = EygarsElderGuardian.id("geo/guardian_trident.geo.json"),
                TEXTURE = EygarsElderGuardian.id("textures/entity/guardian_trident.png"),
                CLIPS = EygarsElderGuardian.id("animations/guardian_trident.animation.json");

        @Override
        public ResourceLocation getModelResource(GuardianTrident t) {
            return GEO;
        }

        @Override
        public ResourceLocation getTextureResource(GuardianTrident t) {
            return TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(GuardianTrident t) {
            return CLIPS;
        }
    }

    public GuardianTridentRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        withScale(SCALE);
        addRenderLayer(
                new AutoGlowingGeoLayer<>(this) {
                    @Override
                    protected RenderType getRenderType(GuardianTrident t, MultiBufferSource buf) {
                        return GlowTypes.STEADY.apply(
                                AutoGlowingTexture.getEmissiveResource(getTextureResource(t)));
                    }
                });
    }

    @Override
    protected void applyRotations(
            GuardianTrident t, PoseStack ps, float age, float bodyYaw, float pt, float scale) {
        ps.mulPose(Axis.YP.rotationDegrees(t.getViewYRot(pt)));
        ps.mulPose(Axis.ZP.rotationDegrees(t.tilt(pt)));
        ps.mulPose(Axis.XP.rotationDegrees(90 - t.getViewXRot(pt)));
        ps.translate(0, -GRIP / 16, 0);
    }

    // It has to stand out in dark water.
    @Override
    protected int getBlockLightLevel(GuardianTrident t, BlockPos pos) {
        return Math.max(11, super.getBlockLightLevel(t, pos));
    }

    @Override
    public boolean shouldRender(GuardianTrident t, Frustum f, double x, double y, double z) {
        return t.shouldRender(x, y, z) && f.isVisible(t.getBoundingBox().inflate(5));
    }
}
