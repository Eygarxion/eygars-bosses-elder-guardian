package com.eygarxion.eygarsbosses.elderguardian.boss;

import com.eygarxion.eygarsbosses.elderguardian.EygarsElderGuardian;
import com.eygarxion.eygarsbosses.elderguardian.GuardianConfig;
import com.eygarxion.eygarsbosses.elderguardian.entity.GuardianTrident;
import com.eygarxion.eygarsbosses.elderguardian.mixin.GuardianInvoker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public class GuardianBrain {
    public static final ResourceKey<DamageType> ULT_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, EygarsElderGuardian.id("guardian_ult"));

    private final ElderGuardian g;
    public final ServerBossEvent bar;
    int state = GuardianData.HOVER, action = GuardianData.NONE, actionTicks;
    private int stateSeq, actionSeq;
    LivingEntity target;
    private Vec3 home;
    private boolean arena;

    // The arena is an octagon, its corners are 4.9 blocks farther out than its sides.
    private static final double ARENA_MARGIN = 5;
    private double arenaR = 18, floorY = Double.NaN, ceilY = Double.NaN;
    private Vec3 vel = Vec3.ZERO;
    private int attackCd = 50,
            dashCd = 120,
            tridentCd = 160,
            beamCd = 200,
            tailCd = 80,
            fatigueCd = 20,
            lostTicks;
    private float circle = 1f;
    private int clawSide;
    private final Set<Integer> hitThisAction = new HashSet<>();
    private boolean initialised;

    // Guardians whose bar may still be on someone's screen. A guardian in a chunk that stopped
    // ticking never reaches updateBar again, so the sweep below takes its bar down.
    private static final Set<GuardianBrain> LIVE = Collections.newSetFromMap(new WeakHashMap<>());
    private long lastTick;

    private final Vec3[] lastPts = new Vec3[6];

    private Vec3 dashFrom, dashDir;
    private double dashLen, dashDone, dashAir;
    private int dashLeg;

    private Vec3 beamDir = new Vec3(0, 0, 1);

    private final List<GuardianTrident> tridents = new ArrayList<>();

    private boolean ultUsed, ultActive;
    private int ultPhase, ultT, ultLostT;

    private Vec3 ultSpot;

    private double ultFloor = Double.NaN, ultBest;
    private int ultStall;
    private Vec3 orb;
    private final Map<Integer, Integer> thornsTick = new HashMap<>();

    static final int ULT_MOVE = 0,
            ULT_LAND = 1,
            ULT_RAISE = 2,
            ULT_ORB = 3,
            ULT_LOCK = 4,
            ULT_END = 5;

    public GuardianBrain(ElderGuardian g) {
        this.g = g;
        this.bar =
                (ServerBossEvent)
                        new ServerBossEvent(
                                        g.getDisplayName(),
                                        BossEvent.BossBarColor.BLUE,
                                        BossEvent.BossBarOverlay.PROGRESS)
                                .setDarkenScreen(false);
    }

    public void setArena(Vec3 centre, double radius, double floor, double ceiling) {
        home = centre;
        arena = true;
        arenaR = radius;
        floorY = floor;
        ceilY = ceiling;
    }

    public void setArena(Vec3 centre) {
        home = centre;
        arena = true;
    }

    private GuardianBody body() {
        return ((GuardianAccess) g).eygarsGuardian$body();
    }

    private GuardianPart[] parts() {
        return ((GuardianAccess) g).eygarsGuardian$parts();
    }

    static Vec3 forward(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    static float yawTo(Vec3 d) {
        return (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
    }

    private void setState(int s) {
        if (s == state) return;
        state = s;
        stateSeq = (stateSeq + 1) & 0xFFFF;
        g.getEntityData().set(GuardianData.STATE, s | (stateSeq << 8));
    }

    void setAction(int a) {
        action = a;
        actionTicks = 0;
        hitThisAction.clear();
        Arrays.fill(lastPts, null);
        actionSeq = (actionSeq + 1) & 0xFFFF;
        g.getEntityData().set(GuardianData.ACTION, a | (actionSeq << 8));
        if (a != GuardianData.BEAM_FIRE)
            g.getEntityData().set(GuardianData.BEAM, new Vector3f(0, GuardianData.NONE_Y, 0));
        if (a != GuardianData.DASH_CURL
                && a != GuardianData.DASH_BALL
                && a != GuardianData.DASH_TURN)
            g.getEntityData().set(GuardianData.DASH, new Vector3f());
        if (a != GuardianData.CLAW_R && a != GuardianData.CLAW_L)
            g.getEntityData().set(GuardianData.AIM, 0f);
        // The beam is cut short when its target dies, the eye must not stay lit.
        if (a < GuardianData.BEAM_PREP) g.getEntityData().set(GuardianData.CHARGE, 0f);
    }

    private void sound(SoundEvent ev, float vol, float pitch) {
        g.level()
                .playSound(
                        null,
                        g.getX(),
                        g.getY() + 2.5,
                        g.getZ(),
                        ev,
                        SoundSource.HOSTILE,
                        vol,
                        pitch);
    }

    private static double cfg(ModConfigSpec.DoubleValue v, double d) {
        return GuardianConfig.d(v, d);
    }

    private float hp() {
        return g.getHealth() / Math.max(1f, g.getMaxHealth());
    }

    private double rage() {
        return hp() < 0.5f ? 1.35 : 1.0;
    }

    private ServerLevel level() {
        return (ServerLevel) g.level();
    }

    Vec3 centre() {
        return g.position().add(0, 2.5, 0);
    }

    private boolean inArena(Entity e) {
        Vec3 c = home != null ? home : g.position();
        double dx = e.getX() - c.x, dz = e.getZ() - c.z;
        double r = arena ? arenaR + ARENA_MARGIN : 40;
        if (dx * dx + dz * dz > r * r) return false;
        if (arena && !Double.isNaN(floorY)) return e.getY() >= floorY - 3 && e.getY() <= ceilY + 3;
        return !arena || Math.abs(e.getY() - c.y) < 40;
    }

    private boolean validPlayer(LivingEntity e) {
        if (e == null || !e.isAlive() || e.level() != g.level()) return false;
        if (e instanceof Player p
                && (p.isSpectator()
                        || (p.isCreative()
                                && !GuardianConfig.b(GuardianConfig.TARGET_CREATIVE, false))))
            return false;
        return inArena(e);
    }

    private boolean enemy(LivingEntity e) {
        if (e == g || e instanceof Guardian || !e.isAlive() || e.isSpectator()) return false;
        if (e instanceof Player) return validPlayer(e);
        if (!inArena(e)) return false;
        if (e instanceof OwnableEntity o && o.getOwnerUUID() != null) return true;
        if (e instanceof Mob m && m.getTarget() == g) return true;
        return e == g.getLastHurtByMob() && g.tickCount - g.getLastHurtByMobTimestamp() < 600;
    }

    private void findTarget() {
        if (target != null && !validPlayer(target)) target = null;
        if (target != null && g.tickCount % 30 != 0) return;
        LivingEntity best = null;
        double bd = 1e18;
        for (ServerPlayer p : level().players()) {
            if (!validPlayer(p)) continue;
            double d = p.distanceToSqr(g);
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        if (best == null && g.getLastHurtByMob() != null && enemy(g.getLastHurtByMob()))
            best = g.getLastHurtByMob();
        if (best != null) target = best;
    }

    private List<LivingEntity> enemies() {
        Vec3 c = home != null ? home : g.position();
        double r = arena ? arenaR + ARENA_MARGIN : 40, h = arena ? 64 : 40;
        List<LivingEntity> out =
                new ArrayList<>(
                        level().getEntitiesOfClass(
                                        LivingEntity.class,
                                        new AABB(c, c).inflate(r, h, r),
                                        this::enemy));
        out.sort((a, b) -> Double.compare(a.distanceToSqr(g), b.distanceToSqr(g)));
        return out;
    }

    public void serverTick() {
        if (!initialised) init();
        lastTick = level().getGameTime();
        LIVE.add(this);
        g.setNoGravity(g.isInWater());
        g.yBodyRot = g.getYRot();
        g.yHeadRot = g.getYRot();
        bar.setProgress(g.getHealth() / g.getMaxHealth());
        bar.setName(g.getDisplayName());
        if (g.tickCount % 10 == 0) updateBar();
        if (g.isDeadOrDying()) {
            clearUlt();
            publish();
            return;
        }

        if (--fatigueCd <= 0) {
            fatigueCd = 1200;
            List<ServerPlayer> hit =
                    MobEffectUtil.addEffectToPlayersAround(
                            level(),
                            g,
                            g.position(),
                            arena ? Math.max(50.0, arenaR + 12) : 50.0,
                            new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 6000, 2),
                            1200);
            hit.forEach(
                    p ->
                            p.connection.send(
                                    new ClientboundGameEventPacket(
                                            ClientboundGameEventPacket.GUARDIAN_ELDER_EFFECT,
                                            g.isSilent() ? 0.0f : 1.0f)));
        }
        findTarget();
        attackCd--;
        dashCd--;
        tridentCd--;
        beamCd--;
        tailCd--;
        if (action != GuardianData.NONE) actionTicks++;
        tridents.removeIf(t -> !t.isAlive());
        Vec3 want;
        boolean dashAct =
                action == GuardianData.DASH_CURL
                        || action == GuardianData.DASH_BALL
                        || action == GuardianData.DASH_TURN
                        || action == GuardianData.DASH_OPEN;
        if (ultActive) {
            want = tickUlt();
        } else if (dashAct && (target != null || action != GuardianData.DASH_CURL)) {
            want = tickDash();
        } else if (target == null) {
            if (action != GuardianData.NONE && action != GuardianData.DASH_BALL)
                setAction(GuardianData.NONE);
            if (++lostTicks > 200 && g.tickCount % 20 == 0) g.heal(4f);
            want = steer(home.add(0, 0.5 * Math.sin(g.tickCount * 0.02), 0), 0.12);
            face(want.lengthSqr() > 0.005 ? centre().add(want) : null, 3f);
        } else {
            lostTicks = 0;
            if (action == GuardianData.DASH_CURL
                    || action == GuardianData.DASH_BALL
                    || action == GuardianData.DASH_TURN
                    || action == GuardianData.DASH_OPEN) {
                want = tickDash();
            } else if (action != GuardianData.NONE) {
                want = tickAction();
            } else {
                want = decide();
            }
        }
        if (!isDashing()) {
            double acc = vel.length() > want.length() ? 0.05 : 0.025;
            Vec3 dv = want.subtract(vel);
            double l = dv.length();
            vel = l > acc ? vel.add(dv.scale(acc / l)) : want;
            if (!g.isInWater())
                vel = new Vec3(vel.x * 0.6, Math.max(vel.y - 0.06, -1.2), vel.z * 0.6);
            Vec3 before = g.position();
            g.setDeltaMovement(Vec3.ZERO);
            g.move(MoverType.SELF, vel);
            Vec3 moved = g.position().subtract(before);
            if (g.horizontalCollision || g.verticalCollision) vel = moved;
        }
        setState(
                vel.length() > (state == GuardianData.SWIM ? 0.08 : 0.13)
                        ? GuardianData.SWIM
                        : GuardianData.HOVER);
        publish();

        GuardianBody b = body();
        if (b != null) b.update(parts(), 0f);
        resolveHits();
    }

    private void init() {
        initialised = true;
        if (home == null) home = g.position();
        if (Double.isNaN(floorY)) {
            floorY = home.y - 6;
            ceilY = home.y + 12;
        }

        var hpA = g.getAttribute(Attributes.MAX_HEALTH);
        double want = GuardianConfig.d(GuardianConfig.MAX_HEALTH, 512.0);
        // Config max health changed since the save: keep the share, never refill.
        if (hpA != null && hpA.getBaseValue() != want) {
            float frac = g.getHealth() / Math.max(1f, g.getMaxHealth());
            hpA.setBaseValue(want);
            g.setHealth((float) (want * frac));
        }
        ((GuardianInvoker) g).eygarsGuardian$setMoving(true);
    }

    private void publish() {
        Vector3f now = g.getEntityData().get(GuardianData.VEL);
        if (Math.abs(now.x - vel.x) + Math.abs(now.y - vel.y) + Math.abs(now.z - vel.z) > 2e-4)
            g.getEntityData()
                    .set(
                            GuardianData.VEL,
                            new Vector3f((float) vel.x, (float) vel.y, (float) vel.z));
        int look = target != null && !isDashing() ? target.getId() : -1;
        if (g.getEntityData().get(GuardianData.LOOK) != look)
            g.getEntityData().set(GuardianData.LOOK, look);
    }

    private boolean isDashing() {
        return action == GuardianData.DASH_BALL
                || action == GuardianData.DASH_TURN
                || action == GuardianData.DASH_CURL;
    }

    private void face(Vec3 p, float rate) {
        if (p == null) return;
        Vec3 to = p.subtract(centre());
        if (to.x * to.x + to.z * to.z < 1e-4) return;
        g.setYRot(Mth.approachDegrees(g.getYRot(), yawTo(to), rate));
    }

    private Vec3 clampHome(Vec3 dest) {
        if (home == null) return dest;
        Vec3 d = dest.subtract(home);
        double h = Math.sqrt(d.x * d.x + d.z * d.z), max = arena ? arenaR - 3.5 : 16;
        if (h > max) d = new Vec3(d.x * max / h, d.y, d.z * max / h);
        double y = home.y + d.y;
        // the vault comes down towards the walls
        double low = arena ? 9 * h * h / (arenaR * arenaR) : 0;
        if (!Double.isNaN(floorY)) y = Mth.clamp(y, floorY + 1.6, ceilY - 6 - low);
        return new Vec3(home.x + d.x, y, home.z + d.z);
    }

    private Vec3 steer(Vec3 dest, double speed) {
        return steerTo(clampHome(dest), speed);
    }

    private Vec3 steerTo(Vec3 dest, double speed) {
        Vec3 to = dest.subtract(g.position());
        double len = to.length();
        if (len < 0.3) return Vec3.ZERO;
        Vec3 dir = to.scale(1 / len);
        Vec3 c = centre();
        double look = Math.min(len, 6.0);
        if (blocked(c, c.add(dir.scale(look)))) {
            for (int k = 1; k <= 4; k++) {
                for (int sg = -1; sg <= 1; sg += 2) {
                    Vec3 alt = rot(dir, sg * k * 28);
                    if (!blocked(c, c.add(alt.scale(look)))) {
                        dir = alt;
                        k = 9;
                        break;
                    }
                }
            }
        }
        double sp = Math.min(speed, len * 0.12) * GuardianConfig.d(GuardianConfig.SPEED, 1.0);
        return dir.scale(sp);
    }

    static Vec3 rot(Vec3 v, double deg) {
        double r = Math.toRadians(deg), c = Math.cos(r), s = Math.sin(r);
        return new Vec3(v.x * c - v.z * s, v.y, v.x * s + v.z * c);
    }

    private boolean blocked(Vec3 a, Vec3 b) {
        Vec3 d = b.subtract(a);
        Vec3 side = new Vec3(-d.z, 0, d.x);
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize().scale(1.4);
        for (int k = -1; k <= 1; k++) {
            Vec3 o = side.scale(k);
            HitResult hr =
                    g.level()
                            .clip(
                                    new ClipContext(
                                            a.add(o),
                                            b.add(o),
                                            ClipContext.Block.COLLIDER,
                                            ClipContext.Fluid.NONE,
                                            g));
            if (hr.getType() != HitResult.Type.MISS) return true;
        }
        return false;
    }

    private boolean sees(Vec3 from, Vec3 to) {
        return g.level()
                        .clip(
                                new ClipContext(
                                        from,
                                        to,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        g))
                        .getType()
                == HitResult.Type.MISS;
    }

    private Vec3 decide() {
        Vec3 c = centre();
        Vec3 te = target.getEyePosition();
        Vec3 to = te.subtract(c);
        double dist = Math.sqrt(to.x * to.x + to.z * to.z), dy = to.y;
        float diff = Mth.wrapDegrees(yawTo(to) - g.getYRot());
        double rage = rage();
        boolean los = sees(c, te);
        if (GuardianConfig.b(GuardianConfig.ULT, true)
                && !ultUsed
                && hp() <= cfg(GuardianConfig.ULT_FRACTION, 0.3)) {
            startUlt();
            return Vec3.ZERO;
        }
        if (attackCd <= 0) {
            float r = g.getRandom().nextFloat();

            Vec3 tc = target.getBoundingBox().getCenter();
            Vec3 d3 = tc.subtract(c);
            Vec3 fw = forward(g.getYRot());
            int sideI = (d3.x * -fw.z + d3.z * fw.x) >= 0 ? 0 : 1;
            double reach = reach(sideI), d3l = d3.length();
            if (Math.abs(d3l - reach) < 1.3 && sees(c, tc)) {
                if (tailCd <= 0 && Math.abs(diff) > 100 && Math.abs(dy) < 3.5 && dist < 6.5) {
                    setAction(GuardianData.TAIL);
                    tailCd = (int) (110 / rage);
                    attackCd = (int) (30 / rage);
                    sound(SoundEvents.ELDER_GUARDIAN_FLOP, 3f, 0.5f);
                    return vel.scale(0.3);
                }
                clawSide = sideI;
                setAction(sideI == 0 ? GuardianData.CLAW_R : GuardianData.CLAW_L);
                attackCd = (int) (26 / rage);
                aimStrike(target, sideI);
                return vel.scale(0.3);
            }
            if (dashCd <= 0
                    && dist > 7
                    && dist < 48
                    && los
                    && r < 0.55f
                    && dashClear(c, target.getBoundingBox().getCenter())) {
                startDash();
                return Vec3.ZERO;
            }
            if (tridentCd <= 0 && dist > 6 && los && r < 0.7f) {
                setAction(GuardianData.TRIDENT);
                tridentCd = (int) (200 / rage);
                attackCd = (int) (40 / rage);
                sound(SoundEvents.TRIDENT_RETURN, 3f, 0.6f);
                return Vec3.ZERO;
            }
            if (hp() < cfg(GuardianConfig.BEAM_FRACTION, 0.7)
                    && beamCd <= 0
                    && dist > 5
                    && dist < cfg(GuardianConfig.BEAM_RANGE, 40.0) - 2
                    && los) {
                setAction(GuardianData.BEAM_PREP);
                beamCd = (int) (260 / rage);
                attackCd = (int) (40 / rage);
                beamDir = te.subtract(c).normalize();
                sound(SoundEvents.ELDER_GUARDIAN_CURSE, 2.5f, 1.4f);
                return Vec3.ZERO;
            }
        }

        face(te, 3.0f);
        if (g.getEntityData().get(GuardianData.AIM) != 0f)
            g.getEntityData().set(GuardianData.AIM, 0f);
        if (g.tickCount % 140 == 0) circle = g.getRandom().nextBoolean() ? 1f : -1f;
        Vec3 tcen = target.getBoundingBox().getCenter();
        Vec3 u = tcen.subtract(c);
        double ul = u.length();
        u = ul > 1e-3 ? u.scale(1 / ul) : forward(g.getYRot());
        Vec3 flatU = new Vec3(u.x, 0, u.z);
        Vec3 side =
                flatU.lengthSqr() > 1e-4
                        ? new Vec3(-flatU.z, 0, flatU.x)
                                .normalize()
                                .scale(circle * 2.5 * Math.sin(g.tickCount * 0.03))
                        : Vec3.ZERO;
        double stand = attackCd < 20 ? reach(clawSide) : 7.5;
        Vec3 destC = tcen.subtract(u.scale(stand)).add(attackCd < 20 ? Vec3.ZERO : side);
        Vec3 dest = destC.subtract(0, c.y - g.getY(), 0);
        double sp = dist > 24 ? 0.5 : dist > 12 ? 0.4 : (Math.abs(ul - stand) > 2 ? 0.25 : 0.12);
        Vec3 w = steer(dest, sp * (rage > 1 ? 1.2 : 1.0));

        if (w.length() > 0.2) face(centre().add(w.scale(10)), 5f);
        return w;
    }

    private static double reach(int side) {
        float[] sp = GuardianBody.strike(side);
        return Math.sqrt(sp[0] * sp[0] + sp[1] * sp[1] + sp[2] * sp[2]);
    }

    private void aimStrike(LivingEntity t, int side) {
        float[] sp = GuardianBody.strike(side);
        Vec3 d = t.getBoundingBox().getCenter().subtract(centre());
        double psiT = Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z));
        double r = Math.sqrt(sp[1] * sp[1] + sp[2] * sp[2]), th0 = Math.atan2(sp[1], -sp[2]);

        double lo = -1.25, hi = 1.25;
        for (int i = 0; i < 30; i++) {
            double a = (lo + hi) / 2, th = th0 + a;
            double psi =
                    Math.atan2(
                            r * Math.sin(th),
                            Math.sqrt(sp[0] * sp[0] + Math.pow(r * Math.cos(th), 2)));
            if (psi < psiT) lo = a;
            else hi = a;
        }
        double a = (lo + hi) / 2, th = th0 + a;
        double fwd = r * Math.cos(th);
        float phi = (float) Math.toDegrees(Math.atan2(sp[0], fwd));
        g.setYRot(Mth.approachDegrees(g.getYRot(), yawTo(d) - phi, 9f));
        g.getEntityData().set(GuardianData.AIM, (float) a);
    }

    private Vec3 tickAction() {
        int t = actionTicks;
        switch (action) {
            case GuardianData.CLAW_R, GuardianData.CLAW_L -> {
                int side = action == GuardianData.CLAW_R ? 0 : 1;
                Vec3 keep = vel.scale(0.6);
                if (t < GuardianData.T_CLAW_TRACK && target != null) {
                    aimStrike(target, side);
                    Vec3 tc = target.getBoundingBox().getCenter();
                    Vec3 u = tc.subtract(centre());
                    double ul = u.length();
                    if (ul > 1e-3)
                        keep =
                                steer(
                                        tc.subtract(u.scale(reach(side) / ul))
                                                .subtract(0, centre().y - g.getY(), 0),
                                        0.1);
                }
                if (t == GuardianData.T_CLAW_A - 2)
                    sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3f, 0.5f);
                if (t >= GuardianData.T_CLAW) {
                    setAction(GuardianData.NONE);
                    g.getEntityData().set(GuardianData.AIM, 0f);
                }
                return keep;
            }
            case GuardianData.TAIL -> {
                if (t >= GuardianData.T_TAIL) setAction(GuardianData.NONE);
                return Vec3.ZERO;
            }
            case GuardianData.TRIDENT -> {
                face(target.getEyePosition(), 2.5f);
                if (t == GuardianData.T_TRIDENT_FORM) summonTridents();
                if (t == GuardianData.T_TRIDENT_GO)
                    sound(SoundEvents.TRIDENT_THROW.value(), 3f, 0.7f);
                if (t >= GuardianData.T_TRIDENT) setAction(GuardianData.NONE);
                return Vec3.ZERO;
            }
            case GuardianData.BEAM_PREP -> {
                Vec3 e = eye();
                float ch = Mth.clamp(t / (float) GuardianData.T_BEAM_PREP, 0f, 1f);
                g.getEntityData().set(GuardianData.CHARGE, 0.15f + 0.85f * ch);

                if (t < GuardianData.T_BEAM_PREP - GuardianData.T_BEAM_LOCK && target != null) {
                    face(target.getEyePosition(), 2.5f);
                    Vec3 want = target.getBoundingBox().getCenter().subtract(e).normalize();
                    beamDir = beamDir.add(want.subtract(beamDir).scale(0.3)).normalize();
                }
                if (t >= GuardianData.T_BEAM_PREP) {
                    setAction(GuardianData.BEAM_FIRE);
                    sound(SoundEvents.GUARDIAN_ATTACK, 5f, 0.5f);
                }
                return Vec3.ZERO;
            }
            case GuardianData.BEAM_FIRE -> {
                tickBeam(t);
                if (t >= GuardianData.T_BEAM_FIRE) setAction(GuardianData.BEAM_END);
                return Vec3.ZERO;
            }
            case GuardianData.BEAM_END -> {
                g.getEntityData()
                        .set(
                                GuardianData.CHARGE,
                                Math.max(0f, 1f - t / (float) GuardianData.T_BEAM_END));
                if (t >= GuardianData.T_BEAM_END) {
                    g.getEntityData().set(GuardianData.CHARGE, 0f);
                    setAction(GuardianData.NONE);
                }
                return Vec3.ZERO;
            }
            default -> {
                setAction(GuardianData.NONE);
                return Vec3.ZERO;
            }
        }
    }

    private Vec3 eye() {
        GuardianBody b = body();
        Vec3 p = b != null ? b.pupil() : null;
        return p != null ? p : g.position().add(0, 5.0, 0).add(forward(g.getYRot()).scale(1.0));
    }

    private void tickBeam(int t) {
        Vec3 e = eye();
        if (target != null) {
            Vec3 want = target.getBoundingBox().getCenter().subtract(e).normalize();
            double a = Math.acos(Mth.clamp(beamDir.dot(want), -1, 1));
            double max = rage() > 1 ? 0.045 : 0.032;
            if (a > 1e-4) beamDir = slerp(beamDir, want, Math.min(1, max / a));
            face(e.add(beamDir.scale(10)), 1.5f);
        }
        double range = cfg(GuardianConfig.BEAM_RANGE, 40.0);
        Vec3 end = e.add(beamDir.scale(range));
        HitResult hr =
                g.level()
                        .clip(
                                new ClipContext(
                                        e,
                                        end,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        g));
        if (hr.getType() != HitResult.Type.MISS) end = hr.getLocation();
        g.getEntityData()
                .set(GuardianData.BEAM, new Vector3f((float) end.x, (float) end.y, (float) end.z));
        g.getEntityData().set(GuardianData.CHARGE, 1f);
        if (t % 4 == 0) {
            for (LivingEntity le :
                    g.level()
                            .getEntitiesOfClass(
                                    LivingEntity.class,
                                    new AABB(e, end).inflate(1.5),
                                    x -> x != g && x.isAlive() && !(x instanceof Guardian))) {
                if (segBoxDist(e, end, le.getBoundingBox()) > 0.45) continue;
                le.invulnerableTime = 0;
                le.hurt(
                        g.damageSources().indirectMagic(g, g),
                        (float) cfg(GuardianConfig.BEAM_DAMAGE, 5.0));
            }
            if (t % 12 == 0) sound(SoundEvents.BEACON_AMBIENT, 4f, 1.8f);
        }
    }

    static Vec3 slerp(Vec3 a, Vec3 b, double k) {
        return a.add(b.subtract(a).scale(k)).normalize();
    }

    private void summonTridents() {
        List<LivingEntity> ts = new ArrayList<>();
        for (LivingEntity e : enemies()) if (e instanceof Player || e == target) ts.add(e);
        if (ts.isEmpty() && target != null) ts.add(target);
        if (ts.isEmpty()) return;
        int n = GuardianConfig.i(GuardianConfig.TRIDENT_COUNT, 4);
        if (ts.size() > 1) n = Math.max(n, Math.min(8, ts.size() + 2));
        GuardianBody b = body();
        for (int i = 0; i < n; i++) {
            int side = i % 2;
            int ring = i / 2;
            LivingEntity tgt = ts.get(i % ts.size());

            double up = 1.2 + ring * 0.9, out = 1.1 + ring * 0.5;
            int hold =
                    (GuardianData.T_TRIDENT_GO - GuardianData.T_TRIDENT_FORM)
                            + (ts.size() == 1 ? i * 4 : (i / ts.size()) * 3);
            GuardianTrident tr =
                    new GuardianTrident(
                            level(),
                            g,
                            tgt,
                            side,
                            up,
                            out,
                            hold,
                            (float) cfg(GuardianConfig.TRIDENT_DAMAGE, 9.0));
            Vec3 at = tr.anchor(b);
            tr.moveTo(at.x, at.y, at.z);
            level().addFreshEntity(tr);
            tridents.add(tr);
        }
        sound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 3f, 0.8f);
    }

    private boolean dashClear(Vec3 from, Vec3 to) {
        return !blocked(from, to);
    }

    static final double LANCE_SPEED = 1.35, LANCE_HALF = 3.1, LANCE_R = 1.5;
    static final double LANCE_MAX = 110, LANCE_AIR = 30;

    private void startDash() {
        setAction(GuardianData.DASH_CURL);
        dashFrom = g.position();
        dashCd = (int) (260 / rage());
        attackCd = 30;
        dashDir = target.getBoundingBox().getCenter().subtract(centre()).normalize();
        publishDash(dashDir);
        sound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 4f, 0.55f);
    }

    private void publishDash(Vec3 d) {
        g.getEntityData()
                .set(
                        GuardianData.DASH,
                        d == null
                                ? new Vector3f()
                                : new Vector3f((float) d.x, (float) d.y, (float) d.z));
    }

    private Vec3 tickDash() {
        int t = actionTicks;
        switch (action) {
            case GuardianData.DASH_CURL -> {
                if (t < GuardianData.T_DASH_CURL - 8 && target != null) {
                    dashDir = target.getBoundingBox().getCenter().subtract(centre()).normalize();
                    publishDash(dashDir);
                }
                g.setYRot(Mth.approachDegrees(g.getYRot(), yawTo(dashDir), 14f));
                if (t >= GuardianData.T_DASH_CURL) {
                    dashDone = 0;
                    dashAir = 0;
                    dashLeg = 0;
                    dashLen = LANCE_MAX;
                    setAction(GuardianData.DASH_BALL);
                    sound(SoundEvents.TRIDENT_RIPTIDE_3.value(), 4f, 0.7f);
                }
                return Vec3.ZERO;
            }
            case GuardianData.DASH_BALL -> {
                g.setYRot(yawTo(dashDir));
                Vec3 c0 = centre();
                double left =
                        dashLeg == 1 ? Math.min(LANCE_SPEED, dashLen - dashDone) : LANCE_SPEED;
                double step = lanceFree(c0, dashDir, left);
                boolean hit = step < left - 1e-3;
                Vec3 before = g.position();
                if (step > 0) g.setPos(before.add(dashDir.scale(step)));
                dashDone += step;
                vel = dashDir.scale(step);
                Vec3 c1 = centre();
                lanceSweep(
                        c0.subtract(dashDir.scale(LANCE_HALF)), c1.add(dashDir.scale(LANCE_HALF)));
                if (g.tickCount % 3 == 0) sound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.5f, 1.4f);
                boolean home = dashLeg == 1 && dashDone >= dashLen - 0.05;
                boolean out = dashLeg == 0 && leftWater(c0, c1, step);
                if (dashLeg == 0 && (hit || out || dashDone >= LANCE_MAX)) {
                    dashLen = dashDone;
                    vel = Vec3.ZERO;
                    if (hit) {
                        sound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 2.5f, 0.6f);
                        level().sendParticles(
                                        ParticleTypes.BUBBLE,
                                        c1.x + dashDir.x * LANCE_HALF,
                                        c1.y + dashDir.y * LANCE_HALF,
                                        c1.z + dashDir.z * LANCE_HALF,
                                        24,
                                        0.6,
                                        0.6,
                                        0.6,
                                        0.1);
                    }
                    setAction(GuardianData.DASH_TURN);
                } else if (home || (dashLeg == 1 && hit)) {
                    vel = dashDir.scale(0.2);
                    publishDash(null);
                    setAction(GuardianData.DASH_OPEN);
                }
                return Vec3.ZERO;
            }
            case GuardianData.DASH_TURN -> {
                if (t == 1) {
                    dashDir = dashDir.scale(-1);
                    publishDash(dashDir);
                }
                g.setYRot(
                        Mth.approachDegrees(
                                g.getYRot(), yawTo(dashDir), 180f / GuardianData.T_DASH_TURN + 2));
                if (t >= GuardianData.T_DASH_TURN) {
                    Vec3 back = dashFrom.subtract(g.position());
                    double l = back.length();
                    if (l > 0.5) {
                        dashDir = back.scale(1 / l);
                        publishDash(dashDir);
                    }
                    dashLen = Math.min(l, LANCE_MAX);
                    dashDone = 0;
                    dashLeg = 1;
                    setAction(GuardianData.DASH_BALL);
                }
                return Vec3.ZERO;
            }
            case GuardianData.DASH_OPEN -> {
                if (t >= GuardianData.T_DASH_OPEN) setAction(GuardianData.NONE);
                return Vec3.ZERO;
            }
            default -> {
                return Vec3.ZERO;
            }
        }
    }

    // Nothing stops the dash above the open sea, so outside the arena it turns at the surface.
    private boolean leftWater(Vec3 from, Vec3 to, double step) {
        if (arena || inSea(to)) return false;
        dashAir += step;
        return inSea(from) || dashAir + LANCE_SPEED > LANCE_AIR;
    }

    private boolean inSea(Vec3 p) {
        return level().getFluidState(BlockPos.containing(p)).is(FluidTags.WATER);
    }

    private double lanceFree(Vec3 c, Vec3 d, double max) {
        Vec3 a = Math.abs(d.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 p1 = d.cross(a).normalize().scale(LANCE_R * 0.8),
                p2 = d.cross(p1).normalize().scale(LANCE_R * 0.8);
        Vec3 tip = c.add(d.scale(LANCE_HALF));
        double best = max;
        for (Vec3 o : new Vec3[] {Vec3.ZERO, p1, p1.scale(-1), p2, p2.scale(-1)}) {
            Vec3 s0 = tip.add(o), s1 = s0.add(d.scale(max + 0.4));
            HitResult hr =
                    g.level()
                            .clip(
                                    new ClipContext(
                                            s0,
                                            s1,
                                            ClipContext.Block.COLLIDER,
                                            ClipContext.Fluid.NONE,
                                            g));
            if (hr.getType() != HitResult.Type.MISS)
                best = Math.min(best, Math.max(0, hr.getLocation().distanceTo(s0) - 0.4));
        }

        return best;
    }

    private void lanceSweep(Vec3 a, Vec3 b) {
        for (LivingEntity le :
                g.level()
                        .getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(a, b).inflate(LANCE_R + 1),
                                e -> e != g && e.isAlive() && !(e instanceof Guardian))) {
            if (hitThisAction.contains(le.getId())
                    || segBoxDist(a, b, le.getBoundingBox()) > LANCE_R) continue;
            hitThisAction.add(le.getId());
            le.invulnerableTime = 0;
            if (le.hurt(
                    g.damageSources().mobAttack(g),
                    (float) cfg(GuardianConfig.SPIKE_DAMAGE, 16.0))) {
                Vec3 rel = le.getBoundingBox().getCenter().subtract(a);
                Vec3 off = rel.subtract(dashDir.scale(rel.dot(dashDir)));
                Vec3 push =
                        (off.lengthSqr() > 1e-4 ? off.normalize() : new Vec3(0, 1, 0))
                                .scale(0.9)
                                .add(dashDir.scale(0.5))
                                .add(0, 0.2, 0);
                le.push(push.x, push.y, push.z);
                le.hurtMarked = true;
                le.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), g);
            }
        }
    }

    private void resolveHits() {
        GuardianBody b = body();
        if (b == null || !b.ok()) return;
        int t = actionTicks;
        if ((action == GuardianData.CLAW_R || action == GuardianData.CLAW_L)
                && t >= GuardianData.T_CLAW_A - 1
                && t <= GuardianData.T_CLAW_B) {
            int side = action == GuardianData.CLAW_R ? 0 : 1;
            float dmg = (float) cfg(GuardianConfig.CLAW_DAMAGE, 22.0);
            for (int k = 0; k < 4; k++)
                sweepPoint(
                        k,
                        b.claw(side, k),
                        1.2,
                        dmg,
                        t >= GuardianData.T_CLAW_A,
                        side == 0 ? 70 : -70);
            sweepPoint(4, b.palm(side), 1.3, dmg, t >= GuardianData.T_CLAW_A, side == 0 ? 70 : -70);
        } else if (action == GuardianData.TAIL
                && t >= GuardianData.T_TAIL_A - 1
                && t <= GuardianData.T_TAIL_B) {
            float dmg = (float) cfg(GuardianConfig.TAIL_DAMAGE, 20.0);
            sweepPoint(0, b.fluke(), 1.8, dmg, t >= GuardianData.T_TAIL_A, 0);
            sweepPoint(1, b.tailMid(), 1.5, dmg, t >= GuardianData.T_TAIL_A, 0);
        }
    }

    private void sweepPoint(
            int slot, Vec3 now, double radius, float dmg, boolean live, float pushYaw) {
        if (now == null) return;
        Vec3 prev = lastPts[slot];
        lastPts[slot] = now;
        if (prev == null || !live) return;
        for (LivingEntity le :
                g.level()
                        .getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(prev, now).inflate(radius + 1),
                                e -> e != g && e.isAlive() && !(e instanceof Guardian))) {
            if (hitThisAction.contains(le.getId())
                    || segBoxDist(prev, now, le.getBoundingBox()) > radius) continue;
            hitThisAction.add(le.getId());
            le.invulnerableTime = 0;
            if (le.hurt(g.damageSources().mobAttack(g), dmg)) {
                Vec3 push =
                        pushYaw == 0
                                ? le.position()
                                        .subtract(g.position())
                                        .multiply(1, 0, 1)
                                        .normalize()
                                        .scale(1.6)
                                        .add(0, 0.4, 0)
                                : forward(g.getYRot() + pushYaw).scale(0.9).add(0, 0.2, 0);
                le.push(push.x, push.y, push.z);
                le.hurtMarked = true;
            }
        }
    }

    static double segBoxDist(Vec3 a, Vec3 b, AABB bb) {
        double best = 1e9;
        int n = (int) Math.max(6, a.distanceTo(b) * 2);
        for (int i = 0; i <= n; i++) {
            Vec3 p = a.lerp(b, i / (double) n);
            double dx = Math.max(0, Math.max(bb.minX - p.x, p.x - bb.maxX));
            double dy = Math.max(0, Math.max(bb.minY - p.y, p.y - bb.maxY));
            double dz = Math.max(0, Math.max(bb.minZ - p.z, p.z - bb.maxZ));
            best = Math.min(best, Math.sqrt(dx * dx + dy * dy + dz * dz));
        }
        return best;
    }

    public void onHurt(DamageSource src) {
        if (src.is(DamageTypes.THORNS) || src.is(DamageTypeTags.AVOIDS_GUARDIAN_THORNS)) return;
        if (!(src.getDirectEntity() instanceof LivingEntity att)
                || att != src.getEntity()
                || att == g
                || att instanceof Guardian) return;
        if (att.distanceToSqr(g.position().add(0, 2.5, 0)) > 9 * 9) return;
        Integer last = thornsTick.get(att.getId());
        if (last != null && last == g.tickCount) return;
        thornsTick.put(att.getId(), g.tickCount);
        if (thornsTick.size() > 32) thornsTick.clear();
        att.hurt(g.damageSources().thorns(g), (float) cfg(GuardianConfig.THORNS_DAMAGE, 4.0));
        g.getEntityData().set(GuardianData.TWITCH, g.getEntityData().get(GuardianData.TWITCH) + 1);
        g.level()
                .playSound(
                        null,
                        att.getX(),
                        att.getY(),
                        att.getZ(),
                        SoundEvents.THORNS_HIT,
                        SoundSource.HOSTILE,
                        1.2f,
                        0.8f);
        if (target == null && att instanceof Player) target = att;
    }

    public boolean invulnerable() {
        return ultActive;
    }

    private void startUlt() {
        ultUsed = true;
        ultActive = true;
        ultPhase = ULT_MOVE;
        ultT = 0;
        ultLostT = 0;
        if (arena) {
            ultSpot = null;
            ultFloor = floorY;
        } else pickUltSpot();
        ultBest = Double.MAX_VALUE;
        ultStall = 0;
        if (action != GuardianData.NONE) setAction(GuardianData.NONE);
        g.getEntityData().set(GuardianData.CHARGE, 0.3f);
        sound(SoundEvents.ELDER_GUARDIAN_CURSE, 5f, 0.5f);
    }

    private Vec3 tickUlt() {
        ultT++;
        Vec3 mid = home != null ? home : g.position();

        if (enemies().isEmpty()) {
            if (++ultLostT > 60) {
                endUlt();
                return Vec3.ZERO;
            }
        } else ultLostT = 0;
        switch (ultPhase) {
            case ULT_MOVE -> {
                if (!arena) return ultMoveFree();

                Vec3 dest = new Vec3(mid.x, Double.isNaN(floorY) ? mid.y : floorY + 1.0, mid.z);
                Vec3 to = dest.subtract(g.position());
                face(dest.add(0, 2.5, 0).add(forward(g.getYRot()).scale(3)), 4f);
                if (to.length() < 1.2 || ultT > 500) {
                    ultPhase = ULT_LAND;
                    ultT = 0;
                    setAction(GuardianData.ULT_LAND);
                    return Vec3.ZERO;
                }
                return steer(dest, 0.5);
            }
            case ULT_LAND -> {
                vel = Vec3.ZERO;
                settleOnFloor();
                if (ultT >= GuardianData.T_ULT_LAND) {
                    ultPhase = ULT_RAISE;
                    ultT = 0;
                    setAction(GuardianData.ULT_RAISE);
                }
                return Vec3.ZERO;
            }
            case ULT_RAISE -> {
                settleOnFloor();
                g.getEntityData()
                        .set(GuardianData.CHARGE, 0.3f + 0.5f * ultT / GuardianData.T_ULT_RAISE);
                if (ultT >= GuardianData.T_ULT_RAISE) {
                    ultPhase = ULT_ORB;
                    ultT = 0;
                    setAction(GuardianData.ULT_HOLD);
                    sound(SoundEvents.BEACON_ACTIVATE, 5f, 0.6f);
                }
                return Vec3.ZERO;
            }
            case ULT_ORB -> {
                settleOnFloor();
                orb = orbPos();
                syncUlt(ultT, -1, List.of());
                g.getEntityData().set(GuardianData.CHARGE, 1f);
                if (ultT >= GuardianData.T_ULT_ORB) {
                    ultPhase = ULT_LOCK;
                    ultT = 0;
                    sound(SoundEvents.ELDER_GUARDIAN_CURSE, 5f, 1.0f);
                }
                return Vec3.ZERO;
            }
            case ULT_LOCK -> {
                settleOnFloor();
                orb = orbPos();

                List<LivingEntity> es = enemies();
                List<Object[]> lock = new ArrayList<>();
                for (LivingEntity e : es) lock.add(new Object[] {e, exposed(e)});
                syncUlt(GuardianData.T_ULT_ORB, ultT, lock);
                if (ultT % 20 == 0)
                    sound(
                            SoundEvents.BEACON_AMBIENT,
                            4f,
                            0.8f + ultT / (float) GuardianData.T_ULT_LOCK);
                if (ultT >= GuardianData.T_ULT_LOCK) {
                    float dmg = (float) cfg(GuardianConfig.ULT_DAMAGE, 47.75);
                    DamageSource src =
                            new DamageSource(
                                    level().registryAccess()
                                            .registryOrThrow(Registries.DAMAGE_TYPE)
                                            .getHolderOrThrow(ULT_DAMAGE),
                                    g,
                                    g);
                    for (Object[] o : lock) {
                        if (!(Boolean) o[1]) continue;
                        LivingEntity e = (LivingEntity) o[0];
                        e.invulnerableTime = 0;
                        e.hurt(src, dmg);
                    }
                    sound(SoundEvents.GENERIC_EXPLODE.value(), 4f, 0.6f);
                    sound(SoundEvents.ELDER_GUARDIAN_DEATH, 3f, 1.6f);
                    ultPhase = ULT_END;
                    ultT = 0;
                    setAction(GuardianData.ULT_END);
                }
                return Vec3.ZERO;
            }
            case ULT_END -> {
                int f = Math.max(0, GuardianData.T_ULT_ORB - ultT * 2);
                if (f > 0 && orb != null) syncUlt(f, -1, List.of());
                else clearUltData();
                g.getEntityData().set(GuardianData.CHARGE, Math.max(0f, 1f - ultT / 12f));
                if (ultT >= GuardianData.T_ULT_END) {
                    endUlt();
                    return new Vec3(0, 0.08, 0);
                }
                return ultT > 10 ? new Vec3(0, 0.06, 0) : Vec3.ZERO;
            }
            default -> {
                endUlt();
                return Vec3.ZERO;
            }
        }
    }

    private void pickUltSpot() {
        ultSpot = null;
        ultFloor = Double.NaN;
        Vec3 c = home != null ? home : g.position(), now = g.position();
        double best = Double.MAX_VALUE;
        for (int ring = 0; ring <= 3; ring++) {
            int n = ring == 0 ? 1 : 8;
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI / 4, r = ring * 3.0;
                double x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r;
                double fl = floorBelow(x, Math.max(c.y, now.y) + 2.0, z, 20);
                if (Double.isNaN(fl) || fl < c.y - 14 || fl > c.y + 4) continue;
                Vec3 spot = new Vec3(x, fl + 1.0, z);
                if (!roomAt(spot)) continue;
                if (blocked(centre(), spot.add(0, 2.5, 0))) continue;
                double d = spot.distanceToSqr(now);
                if (d < best) {
                    best = d;
                    ultSpot = spot;
                    ultFloor = fl;
                }
            }
            if (ultSpot != null) break;
        }
    }

    private double floorBelow(double x, double y, double z, int depth) {
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        int bx = Mth.floor(x), bz = Mth.floor(z), top = Mth.floor(y);
        for (int by = top; by > top - depth && by > level().getMinBuildHeight(); by--) {
            mp.set(bx, by, bz);
            var shape = level().getBlockState(mp).getCollisionShape(level(), mp);
            if (!shape.isEmpty()) return by + shape.max(Direction.Axis.Y);
        }
        return Double.NaN;
    }

    private boolean roomAt(Vec3 spot) {
        AABB box =
                new AABB(
                        spot.x - 1.5,
                        spot.y - 0.9,
                        spot.z - 1.5,
                        spot.x + 1.5,
                        spot.y + 6.0,
                        spot.z + 1.5);
        return level().noCollision(g, box);
    }

    private Vec3 ultMoveFree() {
        if (ultSpot == null) {
            beginUltCast();
            return Vec3.ZERO;
        }
        Vec3 to = ultSpot.subtract(g.position());
        double d = to.length();
        face(ultSpot.add(0, 2.5, 0).add(forward(g.getYRot()).scale(3)), 4f);
        if (d < ultBest - 0.25) {
            ultBest = d;
            ultStall = 0;
        } else ultStall++;
        if (d < 1.2 || ultStall > 30 || ultT > 100) {
            if (d >= 1.2) {
                double fl = floorBelow(g.getX(), g.getY() + 0.5, g.getZ(), 4);
                ultFloor = Double.isNaN(fl) || g.getY() - fl > 3.0 ? Double.NaN : fl;
            }
            beginUltCast();
            return Vec3.ZERO;
        }
        return steerTo(ultSpot, 0.5);
    }

    private void beginUltCast() {
        ultPhase = ULT_LAND;
        ultT = 0;
        setAction(GuardianData.ULT_LAND);
    }

    private void settleOnFloor() {
        double fy = arena ? floorY : ultFloor;
        if (Double.isNaN(fy)) return;
        double low = body() != null ? body().lowest(parts()) : g.getY();
        double dy = Mth.clamp(fy - low, -0.12, 0.12);
        if (Math.abs(dy) > 0.01) {
            g.setDeltaMovement(Vec3.ZERO);
            g.move(MoverType.SELF, new Vec3(0, dy, 0));
        }
    }

    private Vec3 orbPos() {
        GuardianBody b = body();
        Vec3 e = eye(), d = b != null ? b.gazeDir() : null;
        if (d == null || d.y < 0.3) d = new Vec3(0, 1, 0);
        Vec3 o = e.add(d.scale(3.2));
        if (!Double.isNaN(ceilY)) o = new Vec3(o.x, Math.min(o.y, ceilY - 2.0), o.z);
        HitResult hr =
                g.level()
                        .clip(
                                new ClipContext(
                                        e,
                                        o,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        g));
        if (hr.getType() != HitResult.Type.MISS) o = hr.getLocation().subtract(d.scale(1.5));
        return o;
    }

    private boolean exposed(LivingEntity e) {
        if (orb == null) return false;
        return sees(orb, e.getBoundingBox().getCenter()) || sees(orb, e.getEyePosition());
    }

    private void syncUlt(int f, int t, List<Object[]> lock) {
        CompoundTag c = new CompoundTag();
        c.putDouble("ox", orb.x);
        c.putDouble("oy", orb.y);
        c.putDouble("oz", orb.z);
        c.putInt("f", f);
        c.putInt("t", t);
        int[] ids = new int[lock.size()];
        byte[] vis = new byte[lock.size()];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = ((Entity) lock.get(i)[0]).getId();
            vis[i] = (byte) ((Boolean) lock.get(i)[1] ? 1 : 0);
        }
        c.putIntArray("ids", ids);
        c.putByteArray("vis", vis);
        g.getEntityData().set(GuardianData.ULT, c);
    }

    private void clearUltData() {
        if (!g.getEntityData().get(GuardianData.ULT).isEmpty())
            g.getEntityData().set(GuardianData.ULT, new CompoundTag());
    }

    private void endUlt() {
        ultActive = false;
        orb = null;
        clearUltData();
        g.getEntityData().set(GuardianData.CHARGE, 0f);
        if (action != GuardianData.NONE) setAction(GuardianData.NONE);
        attackCd = 40;
        dashCd = Math.max(dashCd, 60);
        tridentCd = Math.max(tridentCd, 80);
    }

    private void clearUlt() {
        if (ultActive) endUlt();
        for (GuardianTrident t : tridents) t.discard();
        tridents.clear();
    }

    private void updateBar() {
        Set<ServerPlayer> keep = new HashSet<>();
        if (g.isAlive())
            for (ServerPlayer p : level().players())
                if (!p.hasDisconnected() && (p.distanceToSqr(g) < 48 * 48 || (arena && inArena(p))))
                    keep.add(p);
        for (ServerPlayer p : List.copyOf(bar.getPlayers()))
            if (!keep.contains(p)) bar.removePlayer(p);
        for (ServerPlayer p : keep) bar.addPlayer(p);
    }

    public void onRemoved() {
        bar.removeAllPlayers();
        clearUlt();
    }

    public void hideBar() {
        bar.removeAllPlayers();
        LIVE.remove(this);
    }

    public static void sweepBars(ServerTickEvent.Post e) {
        if (e.getServer().getTickCount() % 10 != 0 || LIVE.isEmpty()) return;
        for (GuardianBrain b : List.copyOf(LIVE)) {
            if (b.g.isRemoved()) b.hideBar();
            else if (b.level().getGameTime() - b.lastTick > 20) b.bar.removeAllPlayers();
        }
    }

    public void forceAction(int a) {
        if (target == null) target = g.level().getNearestPlayer(g, 40);
        if (target == null) return;
        switch (a) {
            case GuardianData.DASH_CURL -> startDash();
            case GuardianData.ULT_LAND -> startUlt();
            case GuardianData.BEAM_PREP -> {
                beamDir = target.getEyePosition().subtract(eye()).normalize();
                setAction(a);
            }
            default -> setAction(a);
        }
    }

    // Old Rtnb* keys on purpose, so guardians saved by Return to New Bosses keep their home.
    public void save(CompoundTag tag) {
        if (home != null) {
            tag.putDouble("RtnbHomeX", home.x);
            tag.putDouble("RtnbHomeY", home.y);
            tag.putDouble("RtnbHomeZ", home.z);
        }
        tag.putBoolean("RtnbArena", arena);
        tag.putDouble("RtnbArenaR", arenaR);
        if (!Double.isNaN(floorY)) {
            tag.putDouble("RtnbFloor", floorY);
            tag.putDouble("RtnbCeil", ceilY);
        }
        tag.putBoolean("RtnbUltUsed", ultUsed);
    }

    public void load(CompoundTag tag) {
        if (tag.contains("RtnbHomeX"))
            home =
                    new Vec3(
                            tag.getDouble("RtnbHomeX"),
                            tag.getDouble("RtnbHomeY"),
                            tag.getDouble("RtnbHomeZ"));
        arena = tag.getBoolean("RtnbArena");
        if (tag.contains("RtnbArenaR")) arenaR = tag.getDouble("RtnbArenaR");
        if (tag.contains("RtnbFloor")) {
            floorY = tag.getDouble("RtnbFloor");
            ceilY = tag.getDouble("RtnbCeil");
        }
        ultUsed = tag.getBoolean("RtnbUltUsed");
    }
}
