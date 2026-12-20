package com.eygarxion.eygarsbosses.elderguardian.mixin;

import com.eygarxion.eygarsbosses.elderguardian.world.MonumentGuard;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMixin {
    @Inject(
            method =
                    "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void eygarsGuardian$guard(
            BlockPos pos,
            BlockState state,
            int flags,
            int recursion,
            CallbackInfoReturnable<Boolean> cir) {
        if (MonumentGuard.refuse(pos.getX(), pos.getY(), pos.getZ())) cir.setReturnValue(false);
    }
}
