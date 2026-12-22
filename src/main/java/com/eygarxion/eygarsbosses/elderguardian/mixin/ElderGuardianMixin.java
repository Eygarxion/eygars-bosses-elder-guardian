package com.eygarxion.eygarsbosses.elderguardian.mixin;

import com.eygarxion.eygarsbosses.elderguardian.ClientHooks;
import com.eygarxion.eygarsbosses.elderguardian.GuardianConfig;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianAccess;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianBody;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianBrain;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianData;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianPart;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ElderGuardian.class)
public abstract class ElderGuardianMixin extends Guardian implements GuardianAccess {
    static {
        GuardianData.STATE =
                SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.INT);
        GuardianData.ACTION =
                SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.INT);
        GuardianData.BEAM =
                SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.VECTOR3);
        GuardianData.VEL =
                SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.VECTOR3);
        GuardianData.LOOK =
                SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.INT);
        GuardianData.CHARGE =
                SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.FLOAT);
        GuardianData.TWITCH =
                SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.INT);
        GuardianData.DASH =
                SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.VECTOR3);
        GuardianData.AIM =
                SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.FLOAT);
        GuardianData.ULT =
                SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.COMPOUND_TAG);
    }

    @Unique private GuardianBrain eygarsGuardian$brain;
    @Unique private GuardianBody eygarsGuardian$body;
    @Unique private GuardianPart[] eygarsGuardian$parts;
    @Unique private boolean eygarsGuardian$tridentDropped;

    protected ElderGuardianMixin(EntityType<? extends Guardian> type, Level level) {
        super(type, level);
    }

    @Unique
    private static boolean eygarsGuardian$on() {
        return GuardianConfig.b(GuardianConfig.ENABLED, true);
    }

    @Override
    public GuardianBrain eygarsGuardian$brain() {
        if (eygarsGuardian$brain == null)
            eygarsGuardian$brain = new GuardianBrain((ElderGuardian) (Object) this);
        return eygarsGuardian$brain;
    }

    @Override
    public GuardianBody eygarsGuardian$body() {
        if (eygarsGuardian$body == null)
            eygarsGuardian$body = new GuardianBody((ElderGuardian) (Object) this);
        return eygarsGuardian$body;
    }

    @Override
    public GuardianPart[] eygarsGuardian$parts() {
        return eygarsGuardian$parts;
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void eygarsGuardian$init(
            EntityType<? extends ElderGuardian> type, Level level, CallbackInfo ci) {
        if (!eygarsGuardian$on()) return;
        AttributeInstance hp = this.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(GuardianConfig.d(GuardianConfig.MAX_HEALTH, 512.0));
        AttributeInstance kb = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) kb.setBaseValue(1.0);
        this.setHealth(this.getMaxHealth());
        this.setPersistenceRequired();
        this.refreshDimensions();
        if (GuardianConfig.b(GuardianConfig.ANIMATED_HITBOXES, true)) {
            eygarsGuardian$parts = GuardianBody.makeParts((ElderGuardian) (Object) this);
            this.setId(
                    EntityAccessor.eygarsGuardian$counter()
                                    .getAndAdd(eygarsGuardian$parts.length + 1)
                            + 1);
        }
    }

    // The attribute stops at 1024, the maxHealth option goes higher. Modifiers of other mods
    // count the same way as in AttributeInstance.
    @Override
    public double getAttributeValue(Holder<Attribute> attribute) {
        AttributeInstance hp =
                eygarsGuardian$on() && attribute.equals(Attributes.MAX_HEALTH)
                        ? this.getAttribute(attribute)
                        : null;
        if (hp == null
                || !(attribute.value() instanceof RangedAttribute range)
                || hp.getBaseValue() <= range.getMaxValue())
            return super.getAttributeValue(attribute);
        double flat = hp.getBaseValue(), share = 1, total = 1;
        for (AttributeModifier m : hp.getModifiers()) {
            switch (m.operation()) {
                case ADD_VALUE -> flat += m.amount();
                case ADD_MULTIPLIED_BASE -> share += m.amount();
                case ADD_MULTIPLIED_TOTAL -> total *= 1 + m.amount();
            }
        }
        return Math.max(range.getMinValue(), flat * share * total);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (eygarsGuardian$parts != null)
            for (int i = 0; i < eygarsGuardian$parts.length; i++)
                eygarsGuardian$parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isMultipartEntity() {
        return eygarsGuardian$parts != null && eygarsGuardian$on();
    }

    @Override
    public PartEntity<?>[] getParts() {
        return eygarsGuardian$parts;
    }

    @Override
    public boolean isPickable() {
        if (eygarsGuardian$on()
                && eygarsGuardian$parts != null
                && eygarsGuardian$body != null
                && eygarsGuardian$body.ok()) return false;
        return super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !eygarsGuardian$on() && super.isPushable();
    }

    @Override
    protected void pushEntities() {
        if (!eygarsGuardian$on()) super.pushEntities();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        if (!eygarsGuardian$on()) return super.getDefaultDimensions(pose);
        return EntityDimensions.scalable(3.0f, 5.0f).withEyeHeight(3.4f);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        if (!eygarsGuardian$on()) return super.getBoundingBoxForCulling();
        return this.getBoundingBox().inflate(8, 6, 8);
    }

    @Override
    public void aiStep() {
        if (!eygarsGuardian$on()) {
            super.aiStep();
            return;
        }
        ElderGuardian self = (ElderGuardian) (Object) this;
        if (this.level().isClientSide) {
            this.noCulling = true;
            if (this.lerpSteps > 0) {
                this.lerpPositionAndRotationStep(
                        this.lerpSteps,
                        this.lerpX,
                        this.lerpY,
                        this.lerpZ,
                        this.lerpYRot,
                        this.lerpXRot);
                --this.lerpSteps;
            }
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();
            eygarsGuardian$body().update(eygarsGuardian$parts, 0f);
            if (ClientHooks.guardianTick != null) ClientHooks.guardianTick.accept(self);
        } else {
            eygarsGuardian$brain().serverTick();
        }
    }

    @Override
    protected float tickHeadTurn(float yRot, float amount) {
        if (!eygarsGuardian$on()) return super.tickHeadTurn(yRot, amount);
        this.yBodyRot = this.getYRot();
        return amount;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (!eygarsGuardian$on() || this.level().isClientSide) return super.hurt(src, amount);
        if (!src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && eygarsGuardian$brain().invulnerable()) return false;
        boolean ok = super.hurt(src, amount);
        if (ok) eygarsGuardian$brain().onHurt(src);
        return ok;
    }

    @Override
    public boolean isPushedByFluid() {
        return !eygarsGuardian$on() && super.isPushedByFluid();
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    protected void tickDeath() {
        if (!eygarsGuardian$on()) {
            super.tickDeath();
            return;
        }
        ++this.deathTime;
        if (this.level().isClientSide) return;
        if (this.deathTime > 24)
            this.move(
                    MoverType.SELF,
                    new Vec3(0, this.deathTime > GuardianData.T_DISSOLVE ? -0.02 : -0.035, 0));
        eygarsGuardian$body().update(eygarsGuardian$parts, 0f);
        if (this.deathTime == GuardianData.T_DROP && !eygarsGuardian$tridentDropped) {
            eygarsGuardian$tridentDropped = true;
            if (this.level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT))
                eygarsGuardian$dropTrident();
        }
        if (this.deathTime >= GuardianData.T_DEATH && !this.isRemoved())
            this.remove(RemovalReason.KILLED);
    }

    @Unique
    private void eygarsGuardian$dropTrident() {
        Vec3 at = eygarsGuardian$body().pupil();
        if (at == null) at = this.position().add(0, 2.5, 0);

        ItemEntity it =
                new ItemEntity(this.level(), at.x, at.y, at.z, new ItemStack(Items.TRIDENT));
        it.setDeltaMovement(0, 0.08, 0);
        it.setDefaultPickUpDelay();
        this.level().addFreshEntity(it);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (eygarsGuardian$brain != null) eygarsGuardian$brain.bar.removePlayer(player);
    }

    // Also runs when the chunk unloads, which never goes through remove().
    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (eygarsGuardian$brain != null) eygarsGuardian$brain.hideBar();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (eygarsGuardian$brain != null) eygarsGuardian$brain.onRemoved();
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (eygarsGuardian$on()) eygarsGuardian$brain().save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (eygarsGuardian$on()) eygarsGuardian$brain().load(tag);
    }
}
