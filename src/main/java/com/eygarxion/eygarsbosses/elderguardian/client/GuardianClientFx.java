package com.eygarxion.eygarsbosses.elderguardian.client;

import com.eygarxion.eygarsbosses.elderguardian.EygarsElderGuardian;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianAccess;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianBody;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianData;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GuardianClientFx {
    private GuardianClientFx() {}

    static final Map<Integer, int[]> TRACK = new HashMap<>();
    private static final BlockParticleOption PRISMARINE =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PRISMARINE.defaultBlockState());
    private static final DustParticleOptions TURQ =
            new DustParticleOptions(new Vector3f(0.55f, 0.95f, 0.88f), 0.8f);

    private record Sample(String bone, float[] p, int o, boolean fin) {}

    private static List<Sample> SAMPLES;

    private static List<Sample> samples() {
        if (SAMPLES == null) {
            SAMPLES = new ArrayList<>();
            try (InputStream in =
                    GuardianClientFx.class.getResourceAsStream(
                            "/assets/eygars_elder_guardian/rig/guardian_dissolve_points.json")) {
                if (in != null) {
                    JsonArray arr =
                            JsonParser.parseReader(
                                            new InputStreamReader(in, StandardCharsets.UTF_8))
                                    .getAsJsonArray();
                    for (JsonElement el : arr) {
                        JsonObject o = el.getAsJsonObject();
                        JsonArray pa = o.getAsJsonArray("p");
                        SAMPLES.add(
                                new Sample(
                                        o.get("b").getAsString(),
                                        new float[] {
                                            pa.get(0).getAsFloat(),
                                            pa.get(1).getAsFloat(),
                                            pa.get(2).getAsFloat()
                                        },
                                        o.get("o").getAsInt(),
                                        o.get("f").getAsInt() == 1));
                    }
                }
            } catch (Exception ex) {
                EygarsElderGuardian.LOG.warn("guardian dissolve points could not be read", ex);
            }
        }
        return SAMPLES;
    }

    static void deathFx(ElderGuardian g, RandomSource rnd) {
        Level lv = g.level();
        int t = g.deathTime;
        GuardianBody body = g instanceof GuardianAccess ig ? ig.eygarsGuardian$body() : null;
        List<Sample> ss = samples();
        if (body == null || ss.isEmpty()) return;
        if (t >= GuardianData.T_DEATH_FADE && t < GuardianData.T_DROP && rnd.nextInt(2) == 0) {
            Sample s = ss.get(rnd.nextInt(ss.size()));
            Vec3 p = body.point(s.bone(), s.p());
            if (p != null) lv.addParticle(ParticleTypes.BUBBLE, p.x, p.y, p.z, 0, 0.05, 0);
        }
        if (t >= GuardianData.T_DISSOLVE && t <= GuardianData.T_DISSOLVE_END) {
            float prog =
                    (t - GuardianData.T_DISSOLVE)
                            / (float) (GuardianData.T_DISSOLVE_END - GuardianData.T_DISSOLVE);
            float a = prog * 260f;
            int n = 0;
            for (int tries = 0; tries < 40 && n < 5; tries++) {
                Sample s = ss.get(rnd.nextInt(ss.size()));
                if (s.o() < a - 2 || s.o() > a + 12) continue;
                Vec3 p = body.point(s.bone(), s.p());
                if (p == null) continue;
                n++;
                double dx = rnd.nextGaussian() * 0.03, dz = rnd.nextGaussian() * 0.03;
                switch (rnd.nextInt(3)) {
                    case 0 -> lv.addParticle(PRISMARINE, p.x, p.y, p.z, dx, 0.02, dz);
                    case 1 ->
                            lv.addParticle(
                                    rnd.nextBoolean() ? ParticleTypes.GLOW : TURQ,
                                    p.x,
                                    p.y,
                                    p.z,
                                    dx,
                                    0.03,
                                    dz);
                    default ->
                            lv.addParticle(
                                    ParticleTypes.BUBBLE, p.x, p.y, p.z, dx * 2, 0.06, dz * 2);
                }
            }
        }
        if (t == GuardianData.T_DROP) {
            Vec3[] eye = GuardianProcedural.EYE.get(g.getId());
            Vec3 c = eye != null ? eye[0] : g.position().add(0, 2.5, 0);
            for (int i = 0; i < 36; i++) {
                double ang = i * Math.PI * 2 / 36;
                lv.addParticle(
                        ParticleTypes.BUBBLE,
                        c.x,
                        c.y,
                        c.z,
                        Math.cos(ang) * 0.35,
                        0.05 + rnd.nextDouble() * 0.1,
                        Math.sin(ang) * 0.35);
                if (i % 3 == 0)
                    lv.addParticle(
                            ParticleTypes.GLOW,
                            c.x,
                            c.y,
                            c.z,
                            Math.cos(ang) * 0.2,
                            0.08,
                            Math.sin(ang) * 0.2);
            }
            for (int i = 0; i < 12; i++)
                lv.addParticle(
                        ParticleTypes.BUBBLE_COLUMN_UP,
                        c.x + rnd.nextGaussian() * 0.5,
                        c.y,
                        c.z + rnd.nextGaussian() * 0.5,
                        0,
                        0.2,
                        0);
        }
    }

    public static void tick(ElderGuardian g) {
        Level lv = g.level();
        RandomSource rnd = lv.random;
        int[] tr = TRACK.computeIfAbsent(g.getId(), k -> new int[] {Integer.MIN_VALUE, 0, 0});
        int ap = g.getEntityData().get(GuardianData.ACTION);
        if (ap != tr[0]) {
            tr[0] = ap;
            tr[1] = 0;
        } else tr[1]++;
        int act = GuardianData.id(ap);
        if (g.deathTime > 0) {
            deathFx(g, rnd);
            return;
        }
        Vector3f v = g.getEntityData().get(GuardianData.VEL);
        double sp = Math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z);
        if (sp > 0.25 && rnd.nextFloat() < sp) {
            lv.addParticle(
                    ParticleTypes.BUBBLE,
                    g.getX() - v.x * 6 + rnd.nextGaussian() * 0.6,
                    g.getY() + 2.5 - v.y * 6 + rnd.nextGaussian() * 0.6,
                    g.getZ() - v.z * 6 + rnd.nextGaussian() * 0.6,
                    0,
                    0.04,
                    0);
        }
        Vector3f dl = g.getEntityData().get(GuardianData.DASH);
        if ((act == GuardianData.DASH_BALL || act == GuardianData.DASH_TURN)
                && dl.lengthSquared() > 0.25f
                && g instanceof GuardianAccess ig) {
            Vec3 d = new Vec3(dl.x, dl.y, dl.z);
            Vec3 a = Math.abs(d.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
            Vec3 p1 = d.cross(a).normalize(), p2 = d.cross(p1).normalize();
            float sp0 = ig.eygarsGuardian$body().motion.spin();
            Vec3 tail = g.position().add(0, 2.5, 0).subtract(d.scale(3.4));
            for (int i = 0; i < 4; i++) {
                double ang = sp0 + i * Math.PI / 2;
                Vec3 o = p1.scale(Math.cos(ang) * 1.3).add(p2.scale(Math.sin(ang) * 1.3));
                Vec3 at = tail.add(o).subtract(d.scale(i * 0.3));
                lv.addParticle(
                        ParticleTypes.BUBBLE,
                        at.x,
                        at.y,
                        at.z,
                        -d.x * 0.15 + o.x * 0.04,
                        -d.y * 0.15 + o.y * 0.04,
                        -d.z * 0.15 + o.z * 0.04);
            }
            if (rnd.nextFloat() < 0.4f)
                lv.addParticle(ParticleTypes.BUBBLE_POP, tail.x, tail.y, tail.z, 0, 0, 0);
        }
        Vec3[] eye = GuardianProcedural.EYE.get(g.getId());
        float ch = g.getEntityData().get(GuardianData.CHARGE);
        if (eye != null && ch > 0.1f && act == GuardianData.BEAM_PREP && rnd.nextFloat() < ch) {
            Vec3 o =
                    new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian())
                            .normalize()
                            .scale(1.8);
            lv.addParticle(
                    ParticleTypes.END_ROD,
                    eye[0].x + o.x,
                    eye[0].y + o.y,
                    eye[0].z + o.z,
                    -o.x * 0.07,
                    -o.y * 0.07,
                    -o.z * 0.07);
        }
        Vector3f end = g.getEntityData().get(GuardianData.BEAM);
        if (end.y > GuardianData.NONE_Y + 1 && tr[1] % 2 == 0) {
            lv.addParticle(
                    ParticleTypes.ELECTRIC_SPARK,
                    end.x,
                    end.y,
                    end.z,
                    rnd.nextGaussian() * 0.1,
                    rnd.nextGaussian() * 0.1,
                    rnd.nextGaussian() * 0.1);
            lv.addParticle(ParticleTypes.BUBBLE_POP, end.x, end.y, end.z, 0, 0, 0);
        }
        CompoundTag ult = g.getEntityData().get(GuardianData.ULT);
        if (ult.contains("ox") && rnd.nextFloat() < 0.6f) {
            Vec3 o =
                    new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian())
                            .normalize()
                            .scale(2.6);
            lv.addParticle(
                    ParticleTypes.END_ROD,
                    ult.getDouble("ox") + o.x,
                    ult.getDouble("oy") + o.y,
                    ult.getDouble("oz") + o.z,
                    -o.x * 0.08,
                    -o.y * 0.08,
                    -o.z * 0.08);
        }
        int tw = g.getEntityData().get(GuardianData.TWITCH);
        if (tw != tr[2]) {
            if (tr[2] != 0 || tw > 1)
                for (int i = 0; i < 8; i++)
                    lv.addParticle(
                            ParticleTypes.CRIT,
                            g.getX() + rnd.nextGaussian() * 1.2,
                            g.getY() + 2.5 + rnd.nextGaussian() * 1.5,
                            g.getZ() + rnd.nextGaussian() * 1.2,
                            rnd.nextGaussian() * 0.3,
                            rnd.nextGaussian() * 0.3,
                            rnd.nextGaussian() * 0.3);
            tr[2] = tw;
        }
    }
}
