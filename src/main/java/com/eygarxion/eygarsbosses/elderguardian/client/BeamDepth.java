package com.eygarxion.eygarsbosses.elderguardian.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/** The beam once more, into the depth buffer only. */
final class BeamDepth extends RenderStateShard {
    private BeamDepth() {
        super("", () -> {}, () -> {});
    }

    static final RenderType TYPE =
            RenderType.create(
                    "eygars_guardian_beam_depth",
                    DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                            .setTextureState(
                                    new TextureStateShard(GuardianRenderer.BEAM, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setWriteMaskState(DEPTH_WRITE)
                            .setOverlayState(OVERLAY)
                            .createCompositeState(false));
}
