package com.eygarxion.eygarsbosses.elderguardian.entity;

import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianAccess;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianBody;
import com.eygarxion.eygarsbosses.elderguardian.registry.ModRegistry;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

public class GuardianTrident extends Projectile {
    private static final EntityDataAccessor<Boolean> FLYING =
            SynchedEntityData.defineId(GuardianTrident.class, EntityDataSerializers.BOOLEAN);
    static final double SPEED = 0.95;
    static final float TURN = (float) Math.toRadians(3.2);
    static final int LIFE = 90;

    private int targetId = -1, side, hold, life;
    private double up, out;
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
            int side,
            double up,
            double out,
            int hold,
            float damage) {
        this(ModRegistry.GUARDIAN_TRIDENT.get(), level);
        setOwner(owner);
        this.targetId = target.getId();
        this.side = side;
        this.up = up;
        this.out = out;
        this.hold = hold;
        this.damage = damage;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(FLYING, false);
    }

    public boolean flying() {
        return this.entityData.get(FLYING);
    }

    public Vec3 anchor(GuardianBody b) {
        Entity o = getOwner();
        if (o == null) return position();
        Vec3 sh = b != null ? b.shoulder(side) : null;
        if (sh == null) sh = o.position().add(0, 4, 0);
        double r = Math.toRadians(o.getYRot());
        Vec3 right = new Vec3(-Math.cos(r), 0, -Math.sin(r));
        return sh.add(right.scale(side == 0 ? out : -out)).add(0, up, 0);
    }

    private LivingEntity target() {
        Entity e = targetId < 0 ? null : level().getEntity(targetId);
        return e instanceof LivingEntity le && le.isAlive() ? le : null;
    }

    private void aimAt(Vec3 d) {
        double h = Math.sqrt(d.x * d.x + d.z * d.z);
        setYRot((float) (Mth.atan2(d.x, d.z) * Mth.RAD_TO_DEG));
        setXRot((float) (Mth.atan2(d.y, h) * Mth.RAD_TO_DEG));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (flying() && tickCount % 2 == 0)
                level().addParticle(ParticleTypes.BUBBLE, getX(), getY(), getZ(), 0, 0, 0);
            else if (!flying() && tickCount % 3 == 0)
                level().addParticle(ParticleTypes.GLOW, getX(), getY(), getZ(), 0, 0.01, 0);
            return;
        }
        Entity o = getOwner();
        LivingEntity t = target();
        if (o == null || !o.isAlive() || ++life > LIFE + hold) {
            vanish();
            return;
        }
        if (!flying()) {
            GuardianBody b = o instanceof GuardianAccess g ? g.eygarsGuardian$body() : null;
            Vec3 at = anchor(b);
            setPos(at.x, at.y, at.z);
            Vec3 aim =
                    (t != null ? t.getBoundingBox().getCenter() : at.add(o.getLookAngle()))
                            .subtract(at);
            if (aim.lengthSqr() > 1e-6) aimAt(aim);
            if (life >= hold) {
                dir = aim.lengthSqr() > 1e-6 ? aim.normalize() : o.getLookAngle();
                this.entityData.set(FLYING, true);
                level().playSound(
                                null,
                                getX(),
                                getY(),
                                getZ(),
                                SoundEvents.TRIDENT_THROW.value(),
                                SoundSource.HOSTILE,
                                1.5f,
                                1.0f);
            }
            return;
        }

        if (t != null) {
            Vec3 want = t.getBoundingBox().getCenter().subtract(position()).normalize();
            double a = Math.acos(Mth.clamp(dir.dot(want), -1, 1));
            if (a > 1e-4)
                dir = dir.add(want.subtract(dir).scale(Math.min(1.0, TURN / a))).normalize();
        }
        Vec3 mv = dir.scale(SPEED);
        setDeltaMovement(mv);
        HitResult hr = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hr.getType() != HitResult.Type.MISS) {
            onHit(hr);
            if (isRemoved()) return;
        }
        setPos(getX() + mv.x, getY() + mv.y, getZ() + mv.z);
        aimAt(mv);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        if (e instanceof PartEntity<?> p) e = p.getParent();
        if (e == getOwner() || e instanceof Guardian || e instanceof GuardianTrident) return false;
        return e instanceof LivingEntity && e.isAlive() && !e.isSpectator();
    }

    @Override
    protected void onHitEntity(EntityHitResult r) {
        Entity e = r.getEntity();
        Entity o = getOwner();
        e.hurt(damageSources().trident(this, o == null ? this : o), damage);
        level().playSound(
                        null,
                        getX(),
                        getY(),
                        getZ(),
                        SoundEvents.TRIDENT_HIT,
                        SoundSource.HOSTILE,
                        1.5f,
                        1.0f);
        vanish();
    }

    @Override
    protected void onHitBlock(BlockHitResult r) {
        level().playSound(
                        null,
                        getX(),
                        getY(),
                        getZ(),
                        SoundEvents.TRIDENT_HIT_GROUND,
                        SoundSource.HOSTILE,
                        1.2f,
                        1.0f);
        vanish();
    }

    private void vanish() {
        if (level() instanceof ServerLevel sl)
            sl.sendParticles(
                    ParticleTypes.BUBBLE_POP, getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0.05);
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
}
