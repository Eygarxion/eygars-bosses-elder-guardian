package com.eygarxion.eygarsbosses.elderguardian.client;

import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianAccess;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianBind;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianBody;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianData;
import com.eygarxion.eygarsbosses.elderguardian.rig.Rig;
import com.eygarxion.eygarsbosses.elderguardian.rig.RigWorld;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.phys.Vec3;

import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GuardianProcedural {
    private GuardianProcedural() {}

    public static final Map<Integer, Vec3[]> EYE = new HashMap<>();

    private static GeoBone[] geo;
    private static GeoModel<?> geoOf;
    private static Rig geoRig;
    private static int[] written;
    private static Rig.Pose scratch;
    private static final RigWorld WORLD = new RigWorld();

    // The hip fins steer: in a turn the one on the inside brakes, the other one folds back.
    private static void rudders(GeoModel<?> model, Rig.Pose p, Rig r) {
        int lat = r.bone("tlat3");
        if (lat < 0) return;
        float turn = p.rot[lat * 3 + 2];
        for (int side = -1; side <= 1; side += 2) {
            GeoBone fin = model.getAnimationProcessor().getBone(side < 0 ? "hfin_r" : "hfin_l");
            if (fin == null) continue;
            fin.setRotY(fin.getRotY() + turn * 0.8f);
            fin.setRotZ(fin.getRotZ() + turn * 0.6f);
        }
    }

    static void apply(
            GeoModel<GuardianAnimatable> model, AnimationState<GuardianAnimatable> state) {
        Entity e = state.getData(DataTickets.ENTITY);
        if (!(e instanceof ElderGuardian g) || !(g instanceof GuardianAccess ig)) return;
        Rig r = GuardianBody.rig();
        if (r == null) return;
        GuardianBody body = ig.eygarsGuardian$body();
        if (body == null) return;
        if (geoOf != model || geoRig != r) {
            geo = new GeoBone[r.n];
            for (int i = 0; i < r.n; i++)
                geo[i] = model.getAnimationProcessor().getBone(r.boneName(i));
            List<Integer> w = new ArrayList<>();
            for (String n :
                    new String[] {
                        "att", "bank", "look", "head", "iris", "tlat1", "tlat2", "tlat3", "tlat4",
                        "tlat5", "tlat6", "flat", "hand_r", "hand_l", "crown", "fan_r", "fan_l",
                        "dspk", "pspk", "sspk_r", "sspk_l", "fspk_r", "fspk_l", "tspk1", "tspk2",
                        "tspk3", "tspk4", "tspk5"
                    }) w.add(r.bone(n));
            for (int k = 0; k < 4; k++)
                for (String s : new String[] {"r", "l"}) {
                    w.add(r.bone("f" + k + "_1_" + s));
                    w.add(r.bone("f" + k + "_2_" + s));
                }
            written = w.stream().filter(i -> i >= 0).mapToInt(Integer::intValue).toArray();
            scratch = r.newPose();
            geoOf = model;
            geoRig = r;
        }
        Rig.Pose p = scratch;
        for (int i = 0; i < r.n; i++) {
            GeoBone b = geo[i];
            if (b == null) continue;
            p.rot[i * 3] = b.getRotX();
            p.rot[i * 3 + 1] = b.getRotY();
            p.rot[i * 3 + 2] = b.getRotZ();
            p.pos[i * 3] = b.getPosX();
            p.pos[i * 3 + 1] = b.getPosY();
            p.pos[i * 3 + 2] = b.getPosZ();
            p.scl[i * 3] = b.getScaleX();
            p.scl[i * 3 + 1] = b.getScaleY();
            p.scl[i * 3 + 2] = b.getScaleZ();
        }
        float pt = state.getPartialTick();
        float yaw = Mth.rotLerp(pt, g.yBodyRotO, g.yBodyRot);
        WORLD.set(
                Mth.lerp(pt, g.xo, g.getX()),
                Mth.lerp(pt, g.yo, g.getY()),
                Mth.lerp(pt, g.zo, g.getZ()),
                yaw,
                GuardianData.PX);
        body.motion.apply(r, p, WORLD, Math.max(1e-4f, pt));
        for (int i : written) {
            GeoBone b = geo[i];
            if (b == null) continue;
            b.updateRotation(p.rot[i * 3], p.rot[i * 3 + 1], p.rot[i * 3 + 2]);
            if (r.boneName(i).equals("iris"))
                b.updatePosition(p.pos[i * 3], p.pos[i * 3 + 1], p.pos[i * 3 + 2]);
        }
        rudders(model, p, r);
        int pu = r.bone("pupil"), hd = r.bone("head");
        if (pu >= 0 && hd >= 0) {
            float[] o = new float[3], d = new float[3];
            p.point(pu, GuardianBind.PUPIL[0], GuardianBind.PUPIL[1], GuardianBind.PUPIL[2], o);
            p.dir(hd, 0, 0, -1, d);
            double th = Math.toRadians(180.0 - yaw), c = Math.cos(th), s = Math.sin(th);
            Vec3 dir = new Vec3(d[0] * c + d[2] * s, d[1], -d[0] * s + d[2] * c);
            EYE.put(
                    g.getId(),
                    new Vec3[] {
                        WORLD.world(o), dir.lengthSqr() > 1e-9 ? dir.normalize() : new Vec3(0, 0, 1)
                    });
        }
    }
}
