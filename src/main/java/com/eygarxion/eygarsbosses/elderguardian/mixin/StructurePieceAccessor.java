package com.eygarxion.eygarsbosses.elderguardian.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(StructurePiece.class)
public interface StructurePieceAccessor {
    @Invoker("getWorldPos")
    BlockPos.MutableBlockPos eygarsGuardian$worldPos(int x, int y, int z);

    @Accessor("boundingBox")
    BoundingBox eygarsGuardian$box();

    @Accessor("boundingBox")
    void eygarsGuardian$setBox(BoundingBox box);
}
