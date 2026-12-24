package com.eygarxion.eygarsbosses.elderguardian.mixin;

import com.eygarxion.eygarsbosses.elderguardian.GuardianConfig;
import com.eygarxion.eygarsbosses.elderguardian.world.GuardedRegion;
import com.eygarxion.eygarsbosses.elderguardian.world.Monument;
import com.eygarxion.eygarsbosses.elderguardian.world.MonumentBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OceanMonumentPieces.MonumentBuilding.class)
public abstract class MonumentBuildingMixin {
    @Inject(
            method = "<init>(Lnet/minecraft/util/RandomSource;IILnet/minecraft/core/Direction;)V",
            at = @At("TAIL"))
    private void eygarsGuardian$grow(
            RandomSource random, int x, int z, Direction dir, CallbackInfo ci) {
        if (!GuardianConfig.b(GuardianConfig.MONUMENT, true)) return;
        StructurePieceAccessor piece = (StructurePieceAccessor) this;
        BoundingBox b = piece.eygarsGuardian$box();
        piece.eygarsGuardian$setBox(
                new BoundingBox(
                        b.minX() - Monument.MARGIN,
                        b.minY() - Monument.DEPTH,
                        b.minZ() - Monument.MARGIN,
                        b.maxX() + Monument.MARGIN,
                        b.maxY(),
                        b.maxZ() + Monument.MARGIN));
    }

    @Inject(method = "postProcess", at = @At("HEAD"), cancellable = true)
    private void eygarsGuardian$build(
            WorldGenLevel level,
            StructureManager sm,
            ChunkGenerator gen,
            RandomSource random,
            BoundingBox box,
            ChunkPos chunk,
            BlockPos pivot,
            CallbackInfo ci) {
        if (!GuardianConfig.b(GuardianConfig.MONUMENT, true)) return;
        ci.cancel();
        GuardedRegion region = level instanceof GuardedRegion r ? r : null;
        if (region != null) region.eygarsGuardian$pause(true);
        new MonumentBuilder(level, Monument.of((StructurePiece) (Object) this), box).build();
        if (region != null) region.eygarsGuardian$pause(false);
    }
}
