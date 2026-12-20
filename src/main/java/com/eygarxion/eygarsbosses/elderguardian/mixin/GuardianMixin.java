package com.eygarxion.eygarsbosses.elderguardian.mixin;

import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Guardian;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** the elder's extra synced data (ElderGuardian has no defineSynchedData of its own) */
@Mixin(Guardian.class)
public abstract class GuardianMixin {
    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void eygarsGuardian$define(SynchedEntityData.Builder b, CallbackInfo ci) {
        if ((Object) this instanceof ElderGuardian) {
            b.define(GuardianData.STATE, 0);
            b.define(GuardianData.ACTION, 0);
            b.define(GuardianData.BEAM, new Vector3f(0, GuardianData.NONE_Y, 0));
            b.define(GuardianData.VEL, new Vector3f());
            b.define(GuardianData.LOOK, -1);
            b.define(GuardianData.CHARGE, 0f);
            b.define(GuardianData.TWITCH, 0);
            b.define(GuardianData.DASH, new Vector3f());
            b.define(GuardianData.AIM, 0f);
            b.define(GuardianData.ULT, new CompoundTag());
        }
    }
}
