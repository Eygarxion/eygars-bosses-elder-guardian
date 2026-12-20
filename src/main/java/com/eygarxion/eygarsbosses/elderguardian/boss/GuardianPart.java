package com.eygarxion.eygarsbosses.elderguardian.boss;

import com.eygarxion.eygarsbosses.elderguardian.rig.HitShape;
import com.eygarxion.eygarsbosses.elderguardian.rig.HitShapeHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * One damageable piece of the Elder Guardian (head, chest, pelvis, upper arm, forearm, hand, tail).
 * It only takes hits and hands them to the Wither; it never pushes anything (the guardian's body is separate).
 */
public final class GuardianPart extends PartEntity<ElderGuardian> implements HitShapeHolder {
    public final String name;
    private final HitShape shape = new HitShape();

    public GuardianPart(ElderGuardian parent, String name) {
        super(parent);
        this.name = name;
        this.refreshDimensions();
    }

    @Override
    public HitShape eygarsGuardian$shape() { return shape; }

    public boolean active() { return shape.active; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() { return shape.active; }

    @Override
    public boolean canBeCollidedWith() { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public ItemStack getPickResult() {
        ItemStack s = getParent().getPickResult();
        return s == null ? ItemStack.EMPTY : s;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (!shape.active || this.isInvulnerableTo(src)) return false;
        ElderGuardian w = getParent();
        if (src.getEntity() == w || src.getDirectEntity() == w) return false;
        return w.hurt(src, amount);
    }

    @Override
    public boolean is(Entity e) { return this == e || getParent() == e; }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public EntityDimensions getDimensions(Pose pose) { return EntityDimensions.scalable(1f, 1f); }
}
