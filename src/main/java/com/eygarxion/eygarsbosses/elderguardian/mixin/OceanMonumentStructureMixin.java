package com.eygarxion.eygarsbosses.elderguardian.mixin;

import com.eygarxion.eygarsbosses.elderguardian.world.MonumentShape;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentStructure;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(OceanMonumentStructure.class)
public abstract class OceanMonumentStructureMixin {
    private static boolean eygarsGuardian$grown(BoundingBox b) {
        return b.getXSpan() == MonumentShape.SIZE + 2 * MonumentShape.GROW_XZ
                && b.getZSpan() == MonumentShape.SIZE + 2 * MonumentShape.GROW_XZ;
    }

    @Redirect(
            method = "regeneratePiecesAfterLoad",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/levelgen/structure/BoundingBox;minX()I"))
    private static int eygarsGuardian$ownMinX(BoundingBox b) {
        return eygarsGuardian$grown(b) ? b.minX() + MonumentShape.GROW_XZ : b.minX();
    }

    @Redirect(
            method = "regeneratePiecesAfterLoad",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/levelgen/structure/BoundingBox;minZ()I"))
    private static int eygarsGuardian$ownMinZ(BoundingBox b) {
        return eygarsGuardian$grown(b) ? b.minZ() + MonumentShape.GROW_XZ : b.minZ();
    }
}
