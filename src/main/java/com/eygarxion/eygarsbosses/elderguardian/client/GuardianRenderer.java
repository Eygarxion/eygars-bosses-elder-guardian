package com.eygarxion.eygarsbosses.elderguardian.client;

import com.eygarxion.eygarsbosses.elderguardian.EygarsElderGuardian;
import com.eygarxion.eygarsbosses.elderguardian.GuardianConfig;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.ElderGuardianRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.texture.AutoGlowingTexture;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoReplacedEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

import java.util.ArrayList;
import java.util.List;

public class GuardianRenderer extends GeoReplacedEntityRenderer<ElderGuardian, GuardianAnimatable> {
    static final ResourceLocation BEAM =
            ResourceLocation.withDefaultNamespace("textures/entity/guardian_beam.png");
    static final ResourceLocation GLOW = EygarsElderGuardian.id("textures/entity/star_glow.png");
    static final ResourceLocation FLARE = EygarsElderGuardian.id("textures/entity/star_flare.png");
    private final ElderGuardianRenderer vanilla;

    private record Line(Vec3 a, Vec3 b, float w) {}

    private final List<Line> solid = new ArrayList<>();

    static final class Model extends GeoModel<GuardianAnimatable> {
        static final ResourceLocation MODEL = EygarsElderGuardian.id("geo/elder_guardian.geo.json");
        static final ResourceLocation TEX =
                EygarsElderGuardian.id("textures/entity/elder_guardian.png");
        static final ResourceLocation ANIM =
                EygarsElderGuardian.id("animations/elder_guardian.animation.json");

        @Override
        public ResourceLocation getModelResource(GuardianAnimatable a) {
            return MODEL;
        }

        @Override
        public ResourceLocation getTextureResource(GuardianAnimatable a) {
            return TEX;
        }

        @Override
        public ResourceLocation getAnimationResource(GuardianAnimatable a) {
            return ANIM;
        }

        @Override
        public RenderType getRenderType(GuardianAnimatable a, ResourceLocation tex) {
            return RenderType.entityCutoutNoCull(tex);
        }

        private boolean warned;

        @Override
        public void setCustomAnimations(
                GuardianAnimatable animatable,
                long instanceId,
                AnimationState<GuardianAnimatable> state) {
            super.setCustomAnimations(animatable, instanceId, state);
            try {
                GuardianProcedural.apply(this, state);
            } catch (RuntimeException ex) {
                if (!warned) {
                    warned = true;
                    EygarsElderGuardian.LOG.warn(
                            "procedural animation layer failed; drawing the plain clip", ex);
                }
            }
        }
    }

    public GuardianRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(), GuardianAnimatable.INSTANCE);
        addRenderLayer(
                new AutoGlowingGeoLayer<>(this) {
                    @Override
                    protected RenderType getRenderType(GuardianAnimatable a, MultiBufferSource b) {
                        return GlowTypes.STEADY.apply(
                                AutoGlowingTexture.getEmissiveResource(getTextureResource(a)));
                    }

                    @Override
                    public void render(
                            PoseStack ps,
                            GuardianAnimatable a,
                            BakedGeoModel m,
                            RenderType t,
                            MultiBufferSource b,
                            VertexConsumer vc,
                            float pt,
                            int light,
                            int overlay) {
                        ElderGuardian e = GuardianRenderer.this.getCurrentEntity();
                        if (e != null && e.deathTime > 0) return;
                        super.render(ps, a, m, t, b, vc, pt, light, overlay);
                    }
                });
        addRenderLayer(new ChargeLayer(this));
        withScale(GuardianData.SCALE);
        this.shadowRadius = 1.6f;
        this.vanilla = new ElderGuardianRenderer(ctx);
    }

    @Override
    protected float getDeathMaxRotation(GuardianAnimatable a) {
        return 0f;
    }

    @Override
    public boolean shouldRender(ElderGuardian e, Frustum f, double x, double y, double z) {
        if (!GuardianConfig.b(GuardianConfig.ENABLED, true))
            return vanilla.shouldRender(e, f, x, y, z);
        // The beam and the ultimate reach far outside the body, keep drawing while they run.
        if (e.getEntityData().get(GuardianData.BEAM).y > GuardianData.NONE_Y + 1
                || e.getEntityData().get(GuardianData.ULT).contains("ox")) return true;
        return f.isVisible(e.getBoundingBox().inflate(8, 6, 8));
    }

    @Override
    public boolean shouldShowName(ElderGuardian e) {
        return false;
    }

    static float t(ElderGuardian e, float pt) {
        return e.deathTime + pt;
    }

    static float pale(ElderGuardian e, float pt) {
        return Mth.clamp(
                (t(e, pt) - GuardianData.T_DEATH_FADE)
                        / (float) (GuardianData.T_DISSOLVE - GuardianData.T_DEATH_FADE),
                0f,
                1f);
    }

    static float dissolve(ElderGuardian e, float pt) {
        return Mth.clamp(
                (t(e, pt) - GuardianData.T_DISSOLVE)
                        / (float) (GuardianData.T_DISSOLVE_END - GuardianData.T_DISSOLVE),
                0f,
                1f);
    }

    static float eye(ElderGuardian e, float pt) {
        float t = t(e, pt);
        if (t <= GuardianData.T_DEATH_FADE) return 1f;
        if (t < GuardianData.T_EYE_FLASH - 4)
            return Mth.lerp(
                    Mth.clamp(
                            (t - GuardianData.T_DEATH_FADE)
                                    / (float)
                                            (GuardianData.T_EYE_FLASH
                                                    - 4
                                                    - GuardianData.T_DEATH_FADE),
                            0f,
                            1f),
                    1f,
                    0.3f);
        if (t < GuardianData.T_EYE_FLASH)
            return Mth.lerp((t - (GuardianData.T_EYE_FLASH - 4)) / 4f, 0.3f, 1.5f);
        return Math.max(
                0f,
                Mth.lerp(
                        (t - GuardianData.T_EYE_FLASH)
                                / (float) (GuardianData.T_DROP - GuardianData.T_EYE_FLASH),
                        1.5f,
                        0f));
    }

    @Override
    public ResourceLocation getTextureLocation(GuardianAnimatable a) {
        ElderGuardian e = this.currentEntity;
        if (e != null && e.deathTime > GuardianData.T_DEATH_FADE) {
            ResourceLocation t =
                    GuardianDissolveTexture.at(pale(e, 0f), dissolve(e, 0f), eye(e, 0f));
            if (t != null) return t;
        }
        return super.getTextureLocation(a);
    }

    @Override
    public int getPackedOverlay(GuardianAnimatable a, float u, float pt) {
        ElderGuardian e = this.currentEntity;
        boolean flash = e != null && e.deathTime <= 0 && e.hurtTime > 0;
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(flash));
    }

    @Override
    public void render(
            ElderGuardian e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        if (!GuardianConfig.b(GuardianConfig.ENABLED, true)) {
            vanilla.render(e, yaw, pt, ps, buf, light);
            return;
        }
        super.render(e, yaw, pt, ps, buf, light);
        AnimObserverImpl.drawn(e);
        HitboxDebug.draw(e, ps, buf);
        Vec3 pos =
                new Vec3(
                        Mth.lerp(pt, e.xo, e.getX()),
                        Mth.lerp(pt, e.yo, e.getY()),
                        Mth.lerp(pt, e.zo, e.getZ()));
        Vec3[] eyeInfo = GuardianProcedural.EYE.get(e.getId());
        if (eyeInfo != null && e.deathTime > 0) {
            float ey = eye(e, pt);
            if (ey > 0.03f) {
                Vec3 off = eyeInfo[0].subtract(pos).add(eyeInfo[1].scale(0.2));
                billboard(
                        ps,
                        buf.getBuffer(RenderType.eyes(GLOW)),
                        off,
                        0.8f + 1.6f * Math.min(1.5f, ey),
                        1f,
                        0.7f + 0.2f * Math.min(1f, ey),
                        0.25f + 0.3f * Math.max(0f, ey - 1f),
                        Math.min(1f, 0.25f + 0.5f * ey));
                if (ey > 1.05f)
                    billboard(
                            ps,
                            buf.getBuffer(RenderType.eyes(FLARE)),
                            off,
                            4f * (ey - 1f),
                            1f,
                            0.95f,
                            0.8f,
                            Math.min(1f, (ey - 1f) * 1.6f));
            }
            return;
        }
        if (eyeInfo == null) return;
        Vec3 eye = eyeInfo[0].subtract(pos);
        float time = e.tickCount + pt;

        float ch = e.getEntityData().get(GuardianData.CHARGE);
        if (ch > 0.02f) {
            Vec3 off = eye.add(eyeInfo[1].scale(0.15));
            float r = 1f, gg = Mth.lerp(ch, 0.62f, 0.95f), b = Mth.lerp(ch * ch, 0.12f, 0.9f);
            float pulse = 0.9f + 0.1f * Mth.sin(time * 1.4f);
            VertexConsumer vc = buf.getBuffer(RenderType.eyes(GLOW));
            billboard(
                    ps,
                    vc,
                    off,
                    (0.9f + 1.8f * ch) * pulse,
                    r,
                    gg,
                    b,
                    Math.min(1f, 0.35f + 0.65f * ch));
            if (ch > 0.6f)
                billboard(
                        ps,
                        buf.getBuffer(RenderType.eyes(FLARE)),
                        off,
                        2.5f * (ch - 0.6f) / 0.4f * pulse,
                        1f,
                        0.95f,
                        0.85f,
                        (ch - 0.6f) / 0.4f * 0.8f);
        }

        Vector3f end = e.getEntityData().get(GuardianData.BEAM);
        if (end.y > GuardianData.NONE_Y + 1) {
            Vec3 to = new Vec3(end.x, end.y, end.z).subtract(pos);
            beam(ps, buf, eye, to, 0.38f + 0.06f * Mth.sin(time * 1.3f), time, 255, 205, 120, 235);
            beam(ps, buf, eye, to, 0.16f, time * 1.7f, 255, 250, 235, 255);
        }

        CompoundTag ult = e.getEntityData().get(GuardianData.ULT);
        if (ult != null && ult.contains("ox")) {
            Vec3 orb =
                    new Vec3(ult.getDouble("ox"), ult.getDouble("oy"), ult.getDouble("oz"))
                            .subtract(pos);
            float grow = Mth.clamp(ult.getInt("f") / (float) GuardianData.T_ULT_ORB, 0f, 1f);
            int lt = ult.getInt("t");
            float lock = lt < 0 ? 0f : Mth.clamp(lt / (float) GuardianData.T_ULT_LOCK, 0f, 1f);
            float pulse = 0.9f + 0.1f * Mth.sin(time * (1.2f + lock * 2.5f));
            VertexConsumer g1 = buf.getBuffer(RenderType.eyes(GLOW));
            billboard(
                    ps,
                    g1,
                    orb,
                    (1.2f + 2.4f * grow) * pulse * (1f + 0.25f * lock),
                    1f,
                    0.82f,
                    0.35f,
                    Math.min(1f, 0.5f + 0.5f * grow));
            billboard(ps, g1, orb, (0.8f + 1.4f * grow) * pulse, 1f, 0.97f, 0.85f, grow);
            billboard(
                    ps,
                    buf.getBuffer(RenderType.eyes(FLARE)),
                    orb,
                    (2f + 5f * grow) * pulse,
                    1f,
                    0.85f,
                    0.5f,
                    0.35f * grow + 0.3f * lock);
            beam(
                    ps,
                    buf,
                    eye,
                    orb,
                    0.18f + 0.12f * grow,
                    time,
                    255,
                    215,
                    120,
                    (int) (120 + 135 * grow));
            int[] ids = ult.getIntArray("ids");
            byte[] vis = ult.getByteArray("vis");
            for (int i = 0; i < ids.length; i++) {
                Entity t = e.level().getEntity(ids[i]);
                if (t == null) continue;
                boolean seen = i < vis.length && vis[i] != 0;
                Vec3 tp =
                        new Vec3(
                                        Mth.lerp(pt, t.xo, t.getX()),
                                        Mth.lerp(pt, t.yo, t.getY()) + t.getBbHeight() * 0.55,
                                        Mth.lerp(pt, t.zo, t.getZ()))
                                .subtract(pos);
                if (seen) {
                    float w = 0.05f + 0.22f * lock;
                    beam(
                            ps,
                            buf,
                            orb,
                            tp,
                            w,
                            time * (1f + lock),
                            255,
                            (int) (230 - 60 * lock),
                            (int) (140 - 100 * lock),
                            (int) (110 + 145 * lock));
                } else {
                    Vec3 d = tp.subtract(orb);
                    double L = d.length();
                    if (L > 0.1)
                        beam(
                                ps,
                                buf,
                                orb,
                                orb.add(d.scale(Math.min(1.0, 2.5 / L))),
                                0.04f,
                                time,
                                255,
                                200,
                                120,
                                (int) (60 + 40 * Mth.sin(time * 2.1f)));
                }
            }
        }
        beamDepth(ps, buf);
    }

    // The game draws water after the beam and lays it over it, even water far behind the beam. With
    // the depth of the beam in place only the water in front of it is still drawn.
    private void beamDepth(PoseStack ps, MultiBufferSource buf) {
        if (solid.isEmpty()) return;
        VertexConsumer vc = buf.getBuffer(BeamDepth.TYPE);
        Matrix4f m = ps.last().pose();
        for (Line l : solid) {
            Vec3 dir = l.b.subtract(l.a).normalize();
            Vec3 side = side(dir), up = side.cross(dir).normalize();
            for (Vec3 o : new Vec3[] {side.scale(l.w), up.scale(l.w)})
                quad(
                        vc,
                        m,
                        l.a.subtract(o),
                        l.a.add(o),
                        l.b.add(o),
                        l.b.subtract(o),
                        0f,
                        1f,
                        255,
                        255,
                        255,
                        255);
        }
        solid.clear();
    }

    private static Vec3 side(Vec3 dir) {
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        return (side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side).normalize();
    }

    private void beam(
            PoseStack ps,
            MultiBufferSource buf,
            Vec3 a,
            Vec3 b,
            float w,
            float time,
            int r,
            int g,
            int bl,
            int al) {
        Vec3 d = b.subtract(a);
        float len = (float) d.length();
        if (len < 0.05f) return;
        if (al >= 200) solid.add(new Line(a, b, w));
        Vec3 dir = d.scale(1.0 / len);
        Vec3 side = side(dir);
        Vec3 up = side.cross(dir).normalize();
        float v0 = -time * 0.12f, v1 = v0 + len * 0.5f;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(BEAM));
        Matrix4f m = ps.last().pose();
        for (int k = 0; k < 2; k++) {
            Vec3 o = (k == 0 ? side : up).scale(w);
            quad(vc, m, a.subtract(o), a.add(o), b.add(o), b.subtract(o), v0, v1, r, g, bl, al);
            quad(vc, m, b.subtract(o), b.add(o), a.add(o), a.subtract(o), v1, v0, r, g, bl, al);
        }
    }

    private static void quad(
            VertexConsumer vc,
            Matrix4f m,
            Vec3 a,
            Vec3 b,
            Vec3 c,
            Vec3 d,
            float v0,
            float v1,
            int r,
            int g,
            int bl,
            int al) {
        vert(vc, m, a, 0f, v0, r, g, bl, al);
        vert(vc, m, b, 0.5f, v0, r, g, bl, al);
        vert(vc, m, c, 0.5f, v1, r, g, bl, al);
        vert(vc, m, d, 0f, v1, r, g, bl, al);
    }

    private static void vert(
            VertexConsumer vc, Matrix4f m, Vec3 p, float u, float v, int r, int g, int b, int a) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(0f, 1f, 0f);
    }

    private void billboard(
            PoseStack ps,
            VertexConsumer vc,
            Vec3 c,
            float size,
            float r,
            float g,
            float b,
            float a) {
        ps.pushPose();
        ps.translate(c.x, c.y, c.z);
        ps.mulPose(this.entityRenderDispatcher.cameraOrientation());
        Matrix4f m = ps.last().pose();
        PoseStack.Pose pose = ps.last();
        float h = size * 0.5f;
        int cr = (int) (r * a * 255),
                cg = (int) (g * a * 255),
                cb = (int) (b * a * 255),
                ca = (int) (a * 255);
        vc.addVertex(m, -h, -h, 0)
                .setColor(cr, cg, cb, ca)
                .setUv(0, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, 0, 1, 0);
        vc.addVertex(m, h, -h, 0)
                .setColor(cr, cg, cb, ca)
                .setUv(1, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, 0, 1, 0);
        vc.addVertex(m, h, h, 0)
                .setColor(cr, cg, cb, ca)
                .setUv(1, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, 0, 1, 0);
        vc.addVertex(m, -h, h, 0)
                .setColor(cr, cg, cb, ca)
                .setUv(0, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, 0, 1, 0);
        ps.popPose();
    }
}
