package com.eygarxion.eygarsbosses.elderguardian.mixin;

import com.eygarxion.eygarsbosses.elderguardian.world.MonumentGuard;
import com.eygarxion.eygarsbosses.elderguardian.world.MonumentLocator;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** opens the monument guard for exactly one chunk's FEATURES step (structures + decoration) */
@Mixin(ChunkGenerator.class)
public abstract class WorldGenDecorationMixin {
    @Inject(method = "applyBiomeDecoration", at = @At("HEAD"))
    private void eygarsGuardian$guardOn(WorldGenLevel level, ChunkAccess chunk, StructureManager sm, CallbackInfo ci) {
        MonumentGuard.end();
        MonumentGuard.begin(MonumentLocator.around(sm, chunk.getPos()));
    }

    @Inject(method = "applyBiomeDecoration", at = @At("RETURN"))
    private void eygarsGuardian$guardOff(WorldGenLevel level, ChunkAccess chunk, StructureManager sm, CallbackInfo ci) {
        MonumentGuard.end();
    }
}
