package com.eygarxion.eygarsbosses.elderguardian.boss;

import com.eygarxion.eygarsbosses.elderguardian.rig.Rig;
import com.eygarxion.eygarsbosses.elderguardian.rig.RigWorld;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.ElderGuardian;
import org.joml.Vector3f;

/**
 * The procedural layer of the Elder Guardian, shared by the server (hitboxes, attack points) and the client
 * (the model drawn): it is stepped once per game tick from synced data only, and laid over the animation pose
 * with the partial tick, so both sides arrive at the same pose.
 * <ul>
 *   <li>attitude: at speed the body tips towards its direction of travel (flat when swimming level, head up when
 *       rising, head down when diving) and banks into turns - on the 'att' and 'bank' bones</li>
 *   <li>tail lag: a turn runs down the tail late, segment by segment ('tlat1..6', 'flat')</li>
 *   <li>brake: slowing down, the arms come forward and the hands open against the water</li>
 *   <li>gaze: the eye turns at once (the iris moves in its socket), the head follows ('look'), the body last
 *       (the server turns the whole entity slowly)</li>
 *   <li>spines twitch when they pay a blow back; a flinch when hit</li>
 * </ul>
 */
public final class GuardianMotion {
    // ---- bones (resolved once per rig)
    static final class Bones {
        int att, bank, core, neck, look, head, iris, pupil;
        int[] tlat = new int[7];
        int[] arm = new int[2], fore = new int[2], hand = new int[2];
        int[][] f1 = new int[2][4], f2 = new int[2][4];
        int[] spikes;
        int[] claw2 = new int[8];

        Bones(Rig r) {
            att = r.bone("att"); bank = r.bone("bank"); core = r.bone("core"); neck = r.bone("neck"); look = r.bone("look");
            head = r.bone("head"); iris = r.bone("iris"); pupil = r.bone("pupil");
            for (int i = 0; i < 6; i++) tlat[i] = r.bone("tlat" + (i + 1));
            tlat[6] = r.bone("flat");
            String[] sd = {"r", "l"};
            for (int s = 0; s < 2; s++) {
                arm[s] = r.bone("arm_" + sd[s]); fore[s] = r.bone("fore_" + sd[s]); hand[s] = r.bone("hand_" + sd[s]);
                for (int k = 0; k < 4; k++) { f1[s][k] = r.bone("f" + k + "_1_" + sd[s]); f2[s][k] = r.bone("f" + k + "_2_" + sd[s]); claw2[s * 4 + k] = f2[s][k]; }
            }
            String[] sp = {"crown", "fan_r", "fan_l", "dspk", "pspk", "sspk_r", "sspk_l", "fspk_r", "fspk_l", "tspk1", "tspk2", "tspk3", "tspk4", "tspk5"};
            spikes = new int[sp.length];
            for (int i = 0; i < sp.length; i++) spikes[i] = r.bone(sp[i]);
        }
    }

    private static Bones bones;
    private static Rig bonesRig;

    static Bones bones(Rig r) {
        if (bonesRig != r) { bones = new Bones(r); bonesRig = r; }
        return bones;
    }

    // ---- per tick state (current, previous)
    private int tick = Integer.MIN_VALUE;
    private float pitch, pPitch, bank, pBank, brake, pBrake, flinch, pFlinch, twitch, pTwitch, gazeW, pGazeW, attW, pAttW, aim, pAim, spinRate;
    /** roll about the body's own long axis while it drills through the water as a lance (unwrapped radians) */
    private float spin, pSpin;
    private final float[] lat = new float[7], pLat = new float[7];
    private final float[] yawHist = new float[24];
    private int histI;
    private float lastYaw = Float.NaN, lastSpeed;
    private int lastTwitch = Integer.MIN_VALUE;
    /** smoothed point the head aims at, and the point the eye looks at (world), current and previous tick */
    private double hx, hy, hz, phx, phy, phz, ex, ey, ez, pex, pey, pez;
    private boolean hasAim, pHasAim;

    /** current spin angle (radians) - the client's bubble spiral follows it */
    public float spin() { return spin; }

    static float smooth01(float x) { x = Mth.clamp(x, 0f, 1f); return x * x * (3 - 2 * x); }

    /** where the eye looks this tick: the beam's end while it fires, else the followed entity's eyes */
    static boolean lookPoint(ElderGuardian g, double[] out) {
        Vector3f b = g.getEntityData().get(GuardianData.BEAM);
        if (b.y > GuardianData.NONE_Y + 1) { out[0] = b.x; out[1] = b.y; out[2] = b.z; return true; }
        int id = g.getEntityData().get(GuardianData.LOOK);
        if (id < 0) return false;
        Entity e = g.level().getEntity(id);
        if (e == null) return false;
        out[0] = e.getX(); out[1] = e.getEyeY() - 0.2; out[2] = e.getZ();
        return true;
    }

    /** once per game tick (both sides) */
    public void tick(ElderGuardian g) {
        if (g.tickCount == tick) return;
        boolean first = tick == Integer.MIN_VALUE;
        tick = g.tickCount;
        pPitch = pitch; pBank = bank; pBrake = brake; pFlinch = flinch; pTwitch = twitch; pGazeW = gazeW; pAttW = attW; pAim = aim; pSpin = spin;
        System.arraycopy(lat, 0, pLat, 0, lat.length);
        phx = hx; phy = hy; phz = hz; pex = ex; pey = ey; pez = ez; pHasAim = hasAim;

        boolean dead = g.deathTime > 0;
        int act = GuardianData.id(g.getEntityData().get(GuardianData.ACTION));
        Vector3f v = g.getEntityData().get(GuardianData.VEL);
        float sh = (float) Math.sqrt(v.x * v.x + v.z * v.z), sp = (float) Math.sqrt(sh * sh + v.y * v.y);
        // ---- attitude: tip towards the direction of travel, more the faster it goes; laid exactly along the line of a dash
        Vector3f dl = g.getEntityData().get(GuardianData.DASH);
        boolean dashing = !dead && dl.lengthSquared() > 0.25f;
        float wantAtt = dead ? 0f : dashing ? 1f : (GuardianData.gaze(act) < 0.5f || act == GuardianData.BEAM_FIRE ? 0f : 1f);
        attW += (wantAtt - attW) * (dashing ? 0.3f : 0.12f);
        float f = smooth01((sp - 0.03f) / 0.2f);
        float wantPitch;
        if (dashing) {
            float dh = (float) Math.sqrt(dl.x * dl.x + dl.z * dl.z);
            wantPitch = -(Mth.HALF_PI - (float) Math.atan2(dl.y, Math.max(1e-4f, dh)));
            pitch += (wantPitch - pitch) * 0.28f;
        } else {
            float elev = (float) Math.atan2(v.y, Math.max(1e-4f, sh));             // radians, + = rising
            wantPitch = Mth.clamp(-(Mth.HALF_PI - elev) * f, -2.6f, 0.2f);      // 'att' rot X (- = head forward)
            pitch += (wantPitch - pitch) * 0.09f;
        }
        // ---- a claw / tail strike aimed up or down at its prey
        float wantAim = dead ? 0f : g.getEntityData().get(GuardianData.AIM);
        aim += (wantAim - aim) * 0.3f;
        // ---- the lance spins about its own long axis, then runs down and settles upright
        boolean drilling = !dead && (act == GuardianData.DASH_BALL || act == GuardianData.DASH_TURN);
        spinRate += ((drilling ? 0.8f : 0f) - spinRate) * (drilling ? 0.25f : 0.12f);
        spin += spinRate;
        if (!drilling && spinRate < 0.06f) {
            float rest = Math.round(spin / Mth.TWO_PI) * Mth.TWO_PI;
            spin += (rest - spin) * 0.2f;
            if (Math.abs(rest - spin) < 1e-3f) { spin -= rest; pSpin -= rest; }
        }
        float yaw = g.getYRot();
        if (Float.isNaN(lastYaw)) lastYaw = yaw;
        float rate = Mth.wrapDegrees(yaw - lastYaw);                                 // deg / tick, + = turning right
        lastYaw = yaw;
        float wantBank = Mth.clamp(rate * 0.045f, -0.5f, 0.5f) * f;
        bank += (wantBank - bank) * 0.12f;
        // ---- the tail completes the turn from behind: each segment takes the turn rate a little later
        yawHist[histI] = rate;
        histI = (histI + 1) % yawHist.length;
        for (int i = 0; i < 7; i++) {
            int delay = 2 + i * 2;
            float r = yawHist[((histI - 1 - delay) % yawHist.length + yawHist.length) % yawHist.length];
            float want = Mth.clamp(r * (0.035f + i * 0.004f), -0.42f, 0.42f) * (0.4f + 0.6f * Math.max(f, 0.25f));
            lat[i] += (want - lat[i]) * 0.3f;
        }
        // ---- brake: losing speed fast, the hands open and push against the water
        float dv = lastSpeed - sp;
        lastSpeed = sp;
        float wantBrake = act == GuardianData.NONE && !dead ? Mth.clamp((dv - 0.004f) * 40f, 0f, 1f) : 0f;
        brake += (wantBrake - brake) * (wantBrake > brake ? 0.35f : 0.08f);
        // ---- spines and flinch
        int tw = g.getEntityData().get(GuardianData.TWITCH);
        if (lastTwitch != Integer.MIN_VALUE && tw != lastTwitch) twitch = 1f;
        lastTwitch = tw;
        twitch *= 0.72f;
        flinch = g.hurtTime > 0 && !dead ? Math.max(flinch * 0.7f, g.hurtTime / (float) Math.max(1, g.hurtDuration)) : flinch * 0.7f;
        // ---- gaze
        float wantGaze = dead ? 0f : GuardianData.gaze(act);
        gazeW += (wantGaze - gazeW) * 0.15f;
        double[] lp = new double[3];
        hasAim = lookPoint(g, lp);
        if (hasAim) {
            ex = lp[0]; ey = lp[1]; ez = lp[2];
            if (!pHasAim) { hx = ex; hy = ey; hz = ez; phx = hx; phy = hy; phz = hz; pex = ex; pey = ey; pez = ez; }
            else { hx += (ex - hx) * 0.2; hy += (ey - hy) * 0.2; hz += (ez - hz) * 0.2; }
        }
        if (first) {
            pPitch = pitch; pBank = bank; pBrake = brake; pFlinch = flinch; pTwitch = twitch; pGazeW = gazeW; pAttW = attW; pAim = aim; pSpin = spin;
            System.arraycopy(lat, 0, pLat, 0, lat.length);
        }
    }

    /**
     * Lays the procedural layer over an animated pose (pose.fk() is done here, and again at the end).
     * pt: 0 on the server (the newest tick), the partial tick on the client.
     */
    public void apply(Rig r, Rig.Pose p, RigWorld world, float pt) {
        Bones b = bones(r);
        float k = pt == 0f ? 1f : pt;
        float aw = Mth.lerp(k, pAttW, attW);
        // absolute bones: never keyed by a clip
        set(p, b.att, Mth.lerp(k, pPitch, pitch) * aw + Mth.lerp(k, pAim, aim) - Mth.lerp(k, pFlinch, flinch) * 0.12f, 0, 0);
        set(p, b.bank, 0, Mth.lerp(k, pBank, bank) * aw + Mth.lerp(k, pSpin, spin), 0);
        for (int i = 0; i < 7; i++) set(p, b.tlat[i], 0, 0, Mth.lerp(k, pLat[i], lat[i]));
        // small additive offsets on bones every clip keys
        float br = Mth.lerp(k, pBrake, brake);
        if (br > 1e-3f) {
            for (int s = 0; s < 2; s++) {
                float sg = s == 0 ? 1 : -1;
                p.addRot(b.hand[s], -0.5f * br, 0, sg * 0.2f * br);
                for (int q = 0; q < 4; q++) {
                    p.addRot(b.f1[s][q], -0.45f * br, 0, sg * (q - 1.5f) * 0.12f * br);
                    p.addRot(b.f2[s][q], -0.35f * br, 0, 0);
                }
            }
        }
        float tw = Mth.lerp(k, pTwitch, twitch);
        if (tw > 1e-3f) for (int sb : b.spikes) p.addRot(sb, -0.35f * tw, 0, 0);
        float fl = Mth.lerp(k, pFlinch, flinch);
        if (fl > 1e-3f) p.addRot(b.head, 0.18f * fl, 0, 0);
        set(p, b.look, 0, 0, 0);
        setPos(p, b.iris, 0, 0, 0);
        p.fk();
        // ---- gaze: the head after the smoothed point, the iris after the real one
        float gw = Mth.lerp(k, pGazeW, gazeW);
        if (gw > 0.01f && (hasAim || pHasAim) && b.head >= 0 && b.look >= 0 && b.iris >= 0) {
            float[] eye = new float[3], fwd = new float[3], tgt = new float[3];
            p.point(b.pupil, GuardianBind.PUPIL[0], GuardianBind.PUPIL[1], GuardianBind.PUPIL[2], eye);
            p.dir(b.head, 0, 0, -1, fwd);
            world.model(Mth.lerp(k, phx, hx), Mth.lerp(k, phy, hy), Mth.lerp(k, phz, hz), tgt);
            float[] want = {tgt[0] - eye[0], tgt[1] - eye[1], tgt[2] - eye[2]};
            float ang = angle(fwd, want);
            if (ang > 1e-3f) {
                float lim = 1.0f;                                         // the head turns at most ~57 deg off the body
                float use = Math.min(ang, lim) * gw;
                float[] q = rotTowards(fwd, want, use);
                p.rotateModelSpace(b.look, q);
                p.fk();
            }
            // iris: what is left of the real direction, in the head's own frame (yaw -> x, pitch -> y)
            world.model(Mth.lerp(k, pex, ex), Mth.lerp(k, pey, ey), Mth.lerp(k, pez, ez), tgt);
            p.point(b.pupil, GuardianBind.PUPIL[0], GuardianBind.PUPIL[1], GuardianBind.PUPIL[2], eye);
            float[] w2 = {tgt[0] - eye[0], tgt[1] - eye[1], tgt[2] - eye[2]};
            float[] hx3 = new float[3], hy3 = new float[3], hz3 = new float[3];
            p.dir(b.head, 1, 0, 0, hx3); p.dir(b.head, 0, 1, 0, hy3); p.dir(b.head, 0, 0, -1, hz3);
            float lx = dot(w2, hx3), ly = dot(w2, hy3), lz = Math.max(1e-3f, dot(w2, hz3));
            float ix = Mth.clamp(lx / lz * 6f, -2.4f, 2.4f) * gw, iy = Mth.clamp(ly / lz * 6f, -1.8f, 1.8f) * gw;
            setPos(p, b.iris, -ix, iy, 0);                                 // GeckoLib position x is mirrored
            p.fk();
        }
    }

    static void set(Rig.Pose p, int bone, float x, float y, float z) {
        if (bone < 0) return;
        p.rot[bone * 3] = p.rig.rot0()[bone * 3] + x;
        p.rot[bone * 3 + 1] = p.rig.rot0()[bone * 3 + 1] + y;
        p.rot[bone * 3 + 2] = p.rig.rot0()[bone * 3 + 2] + z;
    }

    static void setPos(Rig.Pose p, int bone, float x, float y, float z) {
        if (bone < 0) return;
        p.pos[bone * 3] = x; p.pos[bone * 3 + 1] = y; p.pos[bone * 3 + 2] = z;
    }

    static float dot(float[] a, float[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }

    static float angle(float[] a, float[] b) {
        float la = (float) Math.sqrt(dot(a, a)), lb = (float) Math.sqrt(dot(b, b));
        if (la < 1e-6f || lb < 1e-6f) return 0f;
        return (float) Math.acos(Mth.clamp(dot(a, b) / (la * lb), -1f, 1f));
    }

    /** rotation (column major 3x3) turning a towards b by `amount` radians */
    static float[] rotTowards(float[] a, float[] b, float amount) {
        float vx = a[1] * b[2] - a[2] * b[1], vy = a[2] * b[0] - a[0] * b[2], vz = a[0] * b[1] - a[1] * b[0];
        float vl = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (vl < 1e-7f) return new float[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
        return Rig.Pose.axisAngle(vx, vy, vz, amount);
    }
}
