package com.eygarxion.eygarsbosses.elderguardian.mixin;

import com.eygarxion.eygarsbosses.elderguardian.world.MonumentShape;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * When a world is reloaded, vanilla rebuilds the monument from the saved box's corner (minX / minZ). Our monuments
 * save a box grown sideways for the big battle room, so without this the rebuilt monument moved 36 blocks on every
 * reload: chunks generated afterwards got a shifted room, and chunk-shaped bits of natural terrain and cave air were
 * left standing inside the water of the real one. The temple's own corner is used instead.
 */
@Mixin(OceanMonumentStructure.class)
public abstract class OceanMonumentStructureMixin {
    private static boolean eygarsGuardian$grown(BoundingBox b) {
        return b.getXSpan() == MonumentShape.SIZE + 2 * MonumentShape.GROW_XZ && b.getZSpan() == MonumentShape.SIZE + 2 * MonumentShape.GROW_XZ;
    }

    @Redirect(method = "regeneratePiecesAfterLoad", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/BoundingBox;minX()I"))
    private static int eygarsGuardian$ownMinX(BoundingBox b) {
        return eygarsGuardian$grown(b) ? b.minX() + MonumentShape.GROW_XZ : b.minX();
    }

    @Redirect(method = "regeneratePiecesAfterLoad", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/BoundingBox;minZ()I"))
    private static int eygarsGuardian$ownMinZ(BoundingBox b) {
        return eygarsGuardian$grown(b) ? b.minZ() + MonumentShape.GROW_XZ : b.minZ();
    }
}
