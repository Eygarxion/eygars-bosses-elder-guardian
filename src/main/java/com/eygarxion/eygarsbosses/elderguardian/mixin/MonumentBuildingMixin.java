package com.eygarxion.eygarsbosses.elderguardian.mixin;

import com.eygarxion.eygarsbosses.elderguardian.GuardianConfig;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianAccess;
import com.eygarxion.eygarsbosses.elderguardian.world.MonumentGuard;
import com.eygarxion.eygarsbosses.elderguardian.world.MonumentShape;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;
import net.minecraft.world.phys.Vec3;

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
        StructurePieceAccessor acc = (StructurePieceAccessor) this;
        BoundingBox b = acc.eygarsGuardian$box();
        acc.eygarsGuardian$setBox(
                new BoundingBox(
                        b.minX() - MonumentShape.GROW_XZ,
                        b.minY() - MonumentShape.GROW_DOWN,
                        b.minZ() - MonumentShape.GROW_XZ,
                        b.maxX() + MonumentShape.GROW_XZ,
                        b.maxY(),
                        b.maxZ() + MonumentShape.GROW_XZ));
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
        StructurePieceAccessor acc = (StructurePieceAccessor) this;
        BlockState water = Blocks.WATER.defaultBlockState();

        BoundingBox grown = acc.eygarsGuardian$box();
        boolean isGrown = grown.getXSpan() == MonumentShape.SIZE + 2 * MonumentShape.GROW_XZ;
        BoundingBox own =
                isGrown
                        ? new BoundingBox(
                                grown.minX() + MonumentShape.GROW_XZ,
                                grown.minY() + MonumentShape.GROW_DOWN,
                                grown.minZ() + MonumentShape.GROW_XZ,
                                grown.maxX() - MonumentShape.GROW_XZ,
                                grown.maxY(),
                                grown.maxZ() - MonumentShape.GROW_XZ)
                        : grown;
        int lo = isGrown ? MonumentShape.LO : 0,
                hi = isGrown ? MonumentShape.HI : MonumentShape.SIZE - 1;

        MonumentGuard.building(true);
        try {
            build(level, box, own, lo, hi, water);
        } finally {
            MonumentGuard.building(false);
        }
    }

    private void build(
            WorldGenLevel level,
            BoundingBox box,
            BoundingBox own,
            int lo,
            int hi,
            BlockState water) {
        Direction dir = ((StructurePiece) (Object) this).getOrientation();
        for (int x = lo; x <= hi; x++) {
            for (int z = lo; z <= hi; z++) {
                int wx, wz, wy0 = own.minY();
                if (dir == null) {
                    wx = x;
                    wz = z;
                } else
                    switch (dir) {
                        case NORTH -> {
                            wx = own.minX() + x;
                            wz = own.maxZ() - z;
                        }
                        case SOUTH -> {
                            wx = own.minX() + x;
                            wz = own.minZ() + z;
                        }
                        case WEST -> {
                            wx = own.maxX() - z;
                            wz = own.minZ() + x;
                        }
                        case EAST -> {
                            wx = own.minX() + z;
                            wz = own.minZ() + x;
                        }
                        default -> {
                            wx = x;
                            wz = z;
                        }
                    }
                if (wx < box.minX() || wx > box.maxX() || wz < box.minZ() || wz > box.maxZ())
                    continue;
                BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
                for (int y = MonumentShape.Y_MIN; y <= MonumentShape.Y_MAX; y++) {
                    byte b = MonumentShape.block(x, y, z);
                    if (b == MonumentShape.KEEP) continue;
                    mp.set(wx, wy0 + y, wz);
                    if (mp.getY() <= level.getMinBuildHeight() + 1) continue;
                    BlockState st =
                            switch (b) {
                                case MonumentShape.PRIS -> Blocks.PRISMARINE.defaultBlockState();
                                case MonumentShape.BRICK ->
                                        Blocks.PRISMARINE_BRICKS.defaultBlockState();
                                case MonumentShape.DARK ->
                                        Blocks.DARK_PRISMARINE.defaultBlockState();
                                case MonumentShape.LANTERN ->
                                        Blocks.SEA_LANTERN.defaultBlockState();
                                case MonumentShape.GOLD -> Blocks.GOLD_BLOCK.defaultBlockState();
                                case MonumentShape.SPONGE -> Blocks.WET_SPONGE.defaultBlockState();
                                case MonumentShape.HONEY ->
                                        Blocks.HONEYCOMB_BLOCK.defaultBlockState();
                                case MonumentShape.BLACK ->
                                        Blocks.BLACK_CONCRETE.defaultBlockState();
                                case MonumentShape.DARK_HONEY ->
                                        Blocks.ORANGE_TERRACOTTA.defaultBlockState();
                                case MonumentShape.YELLOW ->
                                        Blocks.YELLOW_CONCRETE.defaultBlockState();
                                default -> water;
                            };
                    level.setBlock(mp, st, 2);
                }

                if (x == MonumentShape.BOSS_X
                        && z == MonumentShape.BOSS_Z
                        && GuardianConfig.b(GuardianConfig.ENABLED, true)) {
                    ElderGuardian eg = EntityType.ELDER_GUARDIAN.create(level.getLevel());
                    if (eg != null) {
                        BlockPos bp = new BlockPos(wx, wy0 + MonumentShape.BOSS_Y, wz);
                        eg.heal(eg.getMaxHealth());
                        eg.moveTo(bp.getX() + 0.5, bp.getY(), bp.getZ() + 0.5, 0.0f, 0.0f);
                        ((GuardianAccess) eg)
                                .eygarsGuardian$brain()
                                .setArena(
                                        new Vec3(bp.getX() + 0.5, bp.getY(), bp.getZ() + 0.5),
                                        MonumentShape.ARENA_R,
                                        wy0 + MonumentShape.ARENA_FLOOR + 1.0,
                                        wy0 + MonumentShape.ARENA_TOP + 1.0);
                        eg.finalizeSpawn(
                                level,
                                level.getCurrentDifficultyAt(bp),
                                MobSpawnType.STRUCTURE,
                                null);
                        level.addFreshEntityWithPassengers(eg);
                    }
                }
            }
        }
    }
}
