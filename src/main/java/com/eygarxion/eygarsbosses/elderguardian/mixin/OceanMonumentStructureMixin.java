package com.eygarxion.eygarsbosses.elderguardian.mixin;

import com.eygarxion.eygarsbosses.elderguardian.world.Monument;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentStructure;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(OceanMonumentStructure.class)
public abstract class OceanMonumentStructureMixin {
    // The game builds the pieces anew from the saved corner, ours lies outside the platform.
    @Redirect(
            method = "regeneratePiecesAfterLoad",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/levelgen/structure/BoundingBox;minX()I"))
    private static int eygarsGuardian$ownMinX(BoundingBox b) {
        return b.minX() + Monument.margin(b);
    }

    @Redirect(
            method = "regeneratePiecesAfterLoad",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/levelgen/structure/BoundingBox;minZ()I"))
    private static int eygarsGuardian$ownMinZ(BoundingBox b) {
        return b.minZ() + Monument.margin(b);
    }
}
