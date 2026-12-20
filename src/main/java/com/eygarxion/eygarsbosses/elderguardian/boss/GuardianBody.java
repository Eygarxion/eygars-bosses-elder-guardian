package com.eygarxion.eygarsbosses.elderguardian.boss;

import com.eygarxion.eygarsbosses.elderguardian.rig.AnimObserver;
import com.eygarxion.eygarsbosses.elderguardian.rig.HitShape;
import com.eygarxion.eygarsbosses.elderguardian.rig.Rig;
import com.eygarxion.eygarsbosses.elderguardian.rig.RigWorld;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

public final class GuardianBody {
    public static final String RIG = "guardian", ANIM_FILE = "elder_guardian.animation.json";

    public static final String[] NAMES = {
        "head", "chest", "pelvis", "arm_r", "fore_r", "hand_r", "arm_l", "fore_l", "hand_l",
        "tail1", "tail2", "tail3"
    };

    public static final int PARTS = NAMES.length;
    private static final String P = "animation.elder_guardian.";
    static final double MOVE_BLEND = 8 / 20.0, ACTION_BLEND = 4 / 20.0;

    static boolean loops(int action) {
        return action == GuardianData.DASH_BALL
                || action == GuardianData.BEAM_FIRE
                || action == GuardianData.ULT_HOLD;
    }

    private final ElderGuardian g;
    public final GuardianMotion motion = new GuardianMotion();
    private Rig.Pose pose;
    private final RigWorld world = new RigWorld();
    private int lastClip = Integer.MIN_VALUE, lastTick = Integer.MIN_VALUE;
    private double clipT;
    private float lastSpeed = 1f;
    private boolean ok;

    public GuardianBody(ElderGuardian g) {
        this.g = g;
    }

    public static GuardianPart[] makeParts(ElderGuardian g) {
        GuardianPart[] out = new GuardianPart[PARTS];
        for (int i = 0; i < PARTS; i++) out[i] = new GuardianPart(g, NAMES[i]);
        return out;
    }

    public static Rig rig() {
        return Rig.get(RIG, ANIM_FILE);
    }

    public static int clip(ElderGuardian g) {
        if (g.deathTime > 0) return -1;
        int a = GuardianData.id(g.getEntityData().get(GuardianData.ACTION));
        if (a != GuardianData.NONE && a < GuardianData.ACTION_ANIMS.length) return a;
        return 100 + GuardianData.id(g.getEntityData().get(GuardianData.STATE));
    }

    public static String clipName(int clip) {
        if (clip == -1) return "death";
        if (clip >= 100) return clip - 100 == GuardianData.SWIM ? "swim" : "hover";
        return GuardianData.ACTION_ANIMS[clip];
    }

    public static double swimSpeed(ElderGuardian g) {
        Vector3f v = g.getEntityData().get(GuardianData.VEL);
        return Mth.clamp(Math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z) / 0.22, 0.6, 2.2);
    }

    public boolean update(GuardianPart[] parts, float pt) {
        Rig r = rig();
        if (r == null || r.parts.length != PARTS) return ok = false;
        if (pose == null) pose = r.newPose();
        boolean newTick = pt == 0f && g.tickCount != lastTick;
        if (newTick) {
            lastTick = g.tickCount;
            motion.tick(g);
        }
        int clip = clip(g);
        int packed = clip >= 0 && clip < 100 ? g.getEntityData().get(GuardianData.ACTION) : clip;
        double speed = clip == 100 + GuardianData.SWIM ? swimSpeed(g) : 1.0;
        if (newTick) lastSpeed = (float) speed;
        if (packed != lastClip) {
            lastClip = packed;
            clipT = 0;
        } else if (newTick) clipT += speed / 20.0;
        pose.reset();
        // Client: the clip GeckoLib is drawing right now. Server: the same clip on our own
        // clock, so the claw hits land where the claw is drawn.
        AnimObserver.Observed seen =
                g.level().isClientSide && AnimObserver.client != null
                        ? AnimObserver.client.apply(g)
                        : null;
        if (seen != null && seen.move() != null) {
            Rig.Anim a = r.anim(seen.move().anim());
            if (a != null) pose.apply(a, seen.move().blending() ? 0.0 : seen.move().tick() / 20.0);
        } else {
            Rig.Anim a = r.anim(P + clipName(clip));
            double blend = clip >= 100 ? MOVE_BLEND : ACTION_BLEND;
            double t = Math.max(0.0, clipT + pt * lastSpeed / 20.0 - blend);
            if (a != null) pose.apply(a, a.loop ? t : Math.min(t, a.length));
        }
        world.set(
                Mth.lerp(pt, g.xo, g.getX()),
                Mth.lerp(pt, g.yo, g.getY()),
                Mth.lerp(pt, g.zo, g.getZ()),
                g.getYRot(),
                GuardianData.PX);
        motion.apply(r, pose, world, pt);
        if (parts != null) {
            boolean on = g.deathTime <= 0;
            for (int i = 0; i < PARTS && i < parts.length; i++) place(parts[i], r.parts[i], on);
        }
        return ok = pose.finite();
    }

    public boolean ok() {
        return ok;
    }

    private static float[][] STRIKE;

    public static float[] strike(int side) {
        if (STRIKE == null) {
            Rig r = rig();
            if (r == null) return new float[] {side == 0 ? 1.5f : -1.5f, 0.5f, -4.0f};
            float[][] out = new float[2][];
            int att = r.bone("att");
            for (int sd = 0; sd < 2; sd++) {
                Rig.Pose p = r.newPose();
                Rig.Anim a = r.anim(P + (sd == 0 ? "claw_r" : "claw_l"));
                if (a != null) p.apply(a, GuardianData.CLAW_STRIKE_T);
                p.fk();
                float[] piv = new float[3], o = new float[3], acc = new float[3];
                p.pivot(att, piv);
                float[][] claws = sd == 0 ? GuardianBind.CLAWS_R : GuardianBind.CLAWS_L;
                String s = sd == 0 ? "r" : "l";
                for (int k = 0; k < 4; k++) {
                    p.point(r.bone("f" + k + "_2_" + s), claws[k][0], claws[k][1], claws[k][2], o);
                    for (int i = 0; i < 3; i++) acc[i] += o[i] / 4f;
                }
                out[sd] =
                        new float[] {
                            (float) ((acc[0] - piv[0]) * GuardianData.PX),
                            (float) ((acc[1] - piv[1]) * GuardianData.PX),
                            (float) ((acc[2] - piv[2]) * GuardianData.PX)
                        };
            }
            STRIKE = out;
        }
        return STRIKE[side];
    }

    public static Vec3 pivotOf(ElderGuardian g) {
        Rig r = rig();
        double y = (66 - 16) * GuardianData.PX;
        return g.position().add(0, y, 0);
    }

    private void place(GuardianPart part, Rig.Part def, boolean on) {
        HitShape shape = part.eygarsGuardian$shape();
        shape.kind = def.kind;
        shape.ox = world.ox;
        shape.oy = world.oy;
        shape.oz = world.oz;
        Vec3 old = part.position();
        AABB bb = world.fill(pose, def, shape);
        shape.active = on && bb != null;
        if (bb == null || !on)
            bb = new AABB(g.getX(), g.getY(), g.getZ(), g.getX(), g.getY(), g.getZ());
        part.setPos((bb.minX + bb.maxX) * 0.5, bb.minY, (bb.minZ + bb.maxZ) * 0.5);
        part.setBoundingBox(bb);
        part.xo = old.x;
        part.yo = old.y;
        part.zo = old.z;
        part.xOld = old.x;
        part.yOld = old.y;
        part.zOld = old.z;
    }

    public Vec3 point(String bone, float[] bind) {
        Rig r = rig();
        if (pose == null || r == null) return null;
        int b = r.bone(bone);
        if (b < 0) return null;
        float[] o = new float[3];
        pose.point(b, bind[0], bind[1], bind[2], o);
        return world.world(o);
    }

    public Vec3 dir(String bone, float x, float y, float z) {
        Rig r = rig();
        if (pose == null || r == null) return null;
        int b = r.bone(bone);
        if (b < 0) return null;
        float[] o = new float[3];
        pose.dir(b, x, y, z, o);
        double th = Math.toRadians(180.0 - g.getYRot()), c = Math.cos(th), s = Math.sin(th);
        Vec3 v = new Vec3(o[0] * c + o[2] * s, o[1], -o[0] * s + o[2] * c);
        return v.lengthSqr() < 1e-9 ? null : v.normalize();
    }

    public Vec3 pupil() {
        return point("pupil", GuardianBind.PUPIL);
    }

    public Vec3 gazeDir() {
        return dir("head", 0, 0, -1);
    }

    public Vec3 claw(int side, int k) {
        return point(
                "f" + k + "_2_" + (side == 0 ? "r" : "l"),
                (side == 0 ? GuardianBind.CLAWS_R : GuardianBind.CLAWS_L)[k]);
    }

    public Vec3 palm(int side) {
        return point(
                "hand_" + (side == 0 ? "r" : "l"),
                side == 0 ? GuardianBind.PALM_R : GuardianBind.PALM_L);
    }

    public Vec3 shoulder(int side) {
        return point(
                "shoulder_" + (side == 0 ? "r" : "l"),
                side == 0 ? GuardianBind.SHOULDER_R : GuardianBind.SHOULDER_L);
    }

    public Vec3 fluke() {
        return point("fluke", GuardianBind.FLUKE);
    }

    public Vec3 tailMid() {
        return point("tail3", GuardianBind.TAIL_MID);
    }

    public Vec3 skullTop() {
        return point("head", GuardianBind.SKULL_TOP);
    }

    public double lowest(GuardianPart[] parts) {
        double lo = Double.MAX_VALUE;
        if (parts != null)
            for (GuardianPart p : parts) if (p.active()) lo = Math.min(lo, p.getBoundingBox().minY);
        return lo == Double.MAX_VALUE ? g.getY() : lo;
    }
}
