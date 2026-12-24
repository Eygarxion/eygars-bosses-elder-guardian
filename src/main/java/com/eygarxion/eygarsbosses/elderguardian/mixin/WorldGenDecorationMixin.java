package com.eygarxion.eygarsbosses.elderguardian.mixin;

import com.eygarxion.eygarsbosses.elderguardian.world.GuardedRegion;
import com.eygarxion.eygarsbosses.elderguardian.world.MonumentLocator;

import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGenerator.class)
public abstract class WorldGenDecorationMixin {
    @Inject(method = "applyBiomeDecoration", at = @At("HEAD"))
    private void eygarsGuardian$guard(
            WorldGenLevel level, ChunkAccess chunk, StructureManager sm, CallbackInfo ci) {
        if (level instanceof GuardedRegion region)
            region.eygarsGuardian$guard(MonumentLocator.around(sm, chunk.getPos()));
    }
}
