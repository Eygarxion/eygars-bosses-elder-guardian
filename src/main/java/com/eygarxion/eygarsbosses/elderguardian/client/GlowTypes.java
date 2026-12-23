package com.eygarxion.eygarsbosses.elderguardian.client;

import com.eygarxion.eygarsbosses.elderguardian.EygarsElderGuardian;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/** Render types for the lights on the body. Fins are single faces, so both draw from both sides. */
final class GlowTypes extends RenderStateShard {
    private GlowTypes() {
        super("", () -> {}, () -> {});
    }

    // The shader takes the fog out of the color and out of the alpha. With normal blending the
    // light would be lost twice and turn dark in the water after a few blocks.
    private static final TransparencyStateShard ONCE =
            new TransparencyStateShard(
                    "eygars_guardian_glow",
                    () -> {
                        RenderSystem.enableBlend();
                        RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
                    },
                    () -> {
                        RenderSystem.disableBlend();
                        RenderSystem.defaultBlendFunc();
                    });

    /** Eye and light organs, always on. */
    static final Function<ResourceLocation, RenderType> STEADY =
            Util.memoize(
                    texture ->
                            RenderType.create(
                                    "eygars_guardian_glow",
                                    DefaultVertexFormat.NEW_ENTITY,
                                    VertexFormat.Mode.QUADS,
                                    1536,
                                    false,
                                    true,
                                    RenderType.CompositeState.builder()
                                            .setShaderState(
                                                    RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                                            .setTextureState(
                                                    new TextureStateShard(texture, false, false))
                                            .setTransparencyState(ONCE)
                                            .setCullState(NO_CULL)
                                            .setOverlayState(OVERLAY)
                                            .setWriteMaskState(COLOR_DEPTH_WRITE)
                                            .createCompositeState(false)));

    /** The gold that gathers in the seams and the eye before the beam, added on top. */
    static final RenderType CHARGE =
            RenderType.create(
                    "eygars_guardian_charge",
                    DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_EYES_SHADER)
                            .setTextureState(
                                    new TextureStateShard(
                                            EygarsElderGuardian.id(
                                                    "textures/entity/elder_guardian_charge.png"),
                                            false,
                                            false))
                            .setTransparencyState(ADDITIVE_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setOverlayState(OVERLAY)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false));
}
