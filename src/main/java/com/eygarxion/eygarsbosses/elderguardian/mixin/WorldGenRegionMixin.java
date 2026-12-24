package com.eygarxion.eygarsbosses.elderguardian.mixin;

import com.eygarxion.eygarsbosses.elderguardian.world.GuardedRegion;
import com.eygarxion.eygarsbosses.elderguardian.world.Monument;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;

@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMixin implements GuardedRegion {
    // null in nearly every region, this is asked for each block of the world
    @Unique private Collection<Monument> eygarsGuardian$monuments;
    @Unique private boolean eygarsGuardian$paused;

    @Override
    public void eygarsGuardian$guard(Collection<Monument> monuments) {
        eygarsGuardian$monuments = monuments.isEmpty() ? null : monuments;
    }

    @Override
    public void eygarsGuardian$pause(boolean paused) {
        eygarsGuardian$paused = paused;
    }

    @ModifyExpressionValue(
            method =
                    "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/WorldGenRegion;ensureCanWrite(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean eygarsGuardian$refuse(boolean allowed, BlockPos pos) {
        if (eygarsGuardian$monuments == null || eygarsGuardian$paused || !allowed) return allowed;
        for (Monument m : eygarsGuardian$monuments)
            if (m.covers(pos.getX(), pos.getY(), pos.getZ())) return false;
        return true;
    }
}
