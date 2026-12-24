package com.eygarxion.eygarsbosses.elderguardian.entity;

import com.eygarxion.eygarsbosses.elderguardian.registry.ModRegistry;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Takes shape in a wide fan in front of the guardian, stands there upright for a moment, then tips
 * toward its target and flies. Its position is a little behind the points, not the middle.
 */
public class GuardianTrident extends Projectile implements GeoEntity {
    private static final int FORM = 0, WAIT = 1, AIM = 2, FLY = 3, STUCK = 4;
    private static final int FORM_TICKS = 16, AIM_TICKS = 9, STUCK_TICKS = 26;

    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(GuardianTrident.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SLOT =
            SynchedEntityData.defineId(GuardianTrident.class, EntityDataSerializers.INT);

    // degrees from straight up, the first two fly first
    private static final int[] FAN = {70, -70, 28, -28, 106, -106, 50, -50};
    private static final double WIDE = 6.8, HIGH = 4.2, AHEAD = 2.6;
    private static final double SPEED = 0.95;
    private static final float TURN = (float) Math.toRadians(3.2);
    private static final int LIFE = 90;

    private static final String P = "animation.guardian_trident.";
    private static final RawAnimation[] CLIPS = {
        RawAnimation.begin().thenPlayAndHold(P + "form"),
        RawAnimation.begin().thenLoop(P + "idle"),
        RawAnimation.begin().thenPlayAndHold(P + "aim"),
        RawAnimation.begin().thenLoop(P + "fly"),
        RawAnimation.begin().thenPlayAndHold(P + "stuck")
    };

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int targetId = -1, hold, life, stuck;
    private float damage = 9f;
    private Vec3 dir;

    public GuardianTrident(EntityType<? extends GuardianTrident> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public GuardianTrident(
            Level level,
            ElderGuardian owner,
            LivingEntity target,
            int slot,
            int hold,
            float damage) {
        this(ModRegistry.GUARDIAN_TRIDENT.get(), level);
        setOwner(owner);
        entityData.set(SLOT, slot % FAN.length);
        this.targetId = target.getId();
        this.hold = hold;
        this.damage = damage;
        Vec3 at = place(owner);
        moveTo(at.x, at.y, at.z, yawTo(target.position().subtract(at)), 90);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(MODE, FORM);
        b.define(SLOT, 0);
    }

    private int mode() {
        return entityData.get(MODE);
    }

    /** How far it leans over to its side of the fan, none of it left once it points at somebody. */
    public float tilt(float pt) {
        if (mode() >= FLY) return 0;
        return FAN[entityData.get(SLOT)] * 0.45f * Mth.clamp(getViewXRot(pt) / 90, 0, 1);
    }

    private Vec3 place(Entity o) {
        double a = Math.toRadians(FAN[entityData.get(SLOT)]), yaw = Math.toRadians(o.getYRot());
        Vec3 ahead = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 from = o.position().add(0, 3, 0);
        double bob = Math.sin((tickCount + entityData.get(SLOT) * 9) * 0.12) * 0.15;
        Vec3 to =
                from.add(right.scale(Math.sin(a) * WIDE))
                        .add(ahead.scale(AHEAD))
                        .add(0, 1.6 + Math.cos(a) * HIGH + bob, 0);
        // no room for the whole fan: closer to the body
        HitResult wall =
                level().clip(
                                new ClipContext(
                                        from,
                                        to,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        this));
        if (wall.getType() == HitResult.Type.MISS) return to;
        double far = wall.getLocation().distanceTo(from);
        return from.add(to.subtract(from).normalize().scale(Math.max(0.5, far - 1)));
    }

    private LivingEntity target() {
        Entity e = targetId < 0 ? null : level().getEntity(targetId);
        return e instanceof LivingEntity le && le.isAlive() ? le : null;
    }

    private static float yawTo(Vec3 d) {
        return (float) (Mth.atan2(d.x, d.z) * Mth.RAD_TO_DEG);
    }

    private static float pitchTo(Vec3 d) {
        return (float) (Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
    }

    @Override
    public void tick() {
        super.tick();
        int m = mode();
        if (level().isClientSide) {
            if (m == FLY)
                level().addParticle(ParticleTypes.BUBBLE, getX(), getY(), getZ(), 0, 0, 0);
            else if (m < FLY && tickCount % 2 == 0)
                level().addParticle(
                                m == FORM ? ParticleTypes.BUBBLE : ParticleTypes.GLOW,
                                getX() + random.nextGaussian() * 0.5,
                                getY() - random.nextDouble() * 4,
                                getZ() + random.nextGaussian() * 0.5,
                                0,
                                0.02,
                                0);
            return;
        }
        if (m == STUCK) {
            if (++stuck > STUCK_TICKS) vanish();
            return;
        }
        Entity o = getOwner();
        if (o == null || !o.isAlive() || ++life > LIFE + hold) {
            vanish();
            return;
        }
        if (m == FLY) fly();
        else wait(o, m);
    }

    // Vanilla turns a projectile along its movement here, these have none while they wait.
    @Override
    public void lerpMotion(double x, double y, double z) {
        setDeltaMovement(x, y, z);
    }

    private void wait(Entity o, int m) {
        Vec3 at = place(o);
        setPos(at.x, at.y, at.z);
        LivingEntity t = target();
        Vec3 to =
                (t != null ? t.getBoundingBox().getCenter() : at.add(o.getLookAngle()))
                        .subtract(at);
        setYRot(Mth.approachDegrees(getYRot(), yawTo(to), 12));
        if (m == FORM && life >= FORM_TICKS) entityData.set(MODE, WAIT);
        int left = hold - life;
        if (left == AIM_TICKS) {
            entityData.set(MODE, AIM);
            sound(SoundEvents.TRIDENT_RETURN, 1.2f, 1.4f);
        }
        if (left < AIM_TICKS) setXRot(Mth.lerp(0.42f, getXRot(), pitchTo(to)));
        if (left > 0) return;
        dir = to.lengthSqr() > 1e-6 ? to.normalize() : o.getLookAngle();
        entityData.set(MODE, FLY);
        sound(SoundEvents.TRIDENT_THROW.value(), 1.8f, 0.8f);
    }

    private void fly() {
        LivingEntity t = target();
        if (t != null) {
            Vec3 want = t.getBoundingBox().getCenter().subtract(position()).normalize();
            double a = Math.acos(Mth.clamp(dir.dot(want), -1, 1));
            if (a > 1e-4)
                dir = dir.add(want.subtract(dir).scale(Math.min(1.0, TURN / a))).normalize();
        }
        Vec3 mv = dir.scale(SPEED), from = position(), to = from.add(mv);
        setDeltaMovement(mv);
        HitResult wall =
                level().clip(
                                new ClipContext(
                                        from,
                                        to,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        this));
        if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
        // three prongs, a good deal wider than the line it flies along
        EntityHitResult hit =
                ProjectileUtil.getEntityHitResult(
                        level(),
                        this,
                        from,
                        to,
                        getBoundingBox().expandTowards(mv).inflate(1.5),
                        this::canHitEntity,
                        0.55f);
        if (hit != null) {
            Entity e = hit.getEntity(), o = getOwner();
            e.hurt(damageSources().trident(this, o == null ? this : o), damage);
            sound(SoundEvents.TRIDENT_HIT, 1.5f, 0.9f);
            vanish();
            return;
        }
        setPos(to.x, to.y, to.z);
        setYRot(yawTo(mv));
        setXRot(pitchTo(mv));
        if (wall.getType() == HitResult.Type.MISS) return;
        entityData.set(MODE, STUCK);
        sound(SoundEvents.TRIDENT_HIT_GROUND, 1.5f, 0.7f);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        if (e instanceof PartEntity<?> p) e = p.getParent();
        if (e == getOwner() || e instanceof Guardian || e instanceof GuardianTrident) return false;
        return e instanceof LivingEntity && e.isAlive() && !e.isSpectator();
    }

    private void sound(SoundEvent ev, float vol, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), ev, SoundSource.HOSTILE, vol, pitch);
    }

    private void vanish() {
        if (level() instanceof ServerLevel sl)
            sl.sendParticles(
                    ParticleTypes.BUBBLE_POP, getX(), getY(), getZ(), 24, 0.7, 0.7, 0.7, 0.08);
        discard();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
                new AnimationController<>(
                        this,
                        "move",
                        0,
                        s -> {
                            // blending would show the whole trident for a moment
                            s.getController().transitionLength(mode() == FORM ? 0 : 3);
                            return s.setAndContinue(CLIPS[mode()]);
                        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
