package com.eygarxion.eygarsbosses.elderguardian.world;

import com.eygarxion.eygarsbosses.elderguardian.mixin.StructurePieceAccessor;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

/** Where a monument stands, which way it looks (its back points to back) and its blocks. */
public record Monument(int minX, int minY, int minZ, Direction back, MonumentPlan plan) {
    /** How far the bounding box of the piece reaches beyond the platform, to the sides and down. */
    public static final int MARGIN = 12, DEPTH = 1 - MonumentPlan.LOW;

    public static Monument of(StructurePiece piece) {
        BoundingBox b = ((StructurePieceAccessor) piece).eygarsGuardian$box();
        int x = b.minX() + margin(b), z = b.minZ() + margin(b), y = b.maxY() - MonumentPlan.HIGH;
        return new Monument(x, y, z, piece.getOrientation(), MonumentPlan.of(Mth.getSeed(x, y, z)));
    }

    /** Older versions saved a wider box, and without this mod it is just as big as the platform. */
    public static int margin(BoundingBox b) {
        return (b.getXSpan() - MonumentPlan.SIZE) / 2;
    }

    int localX(int x, int z) {
        return back.getAxis() == Direction.Axis.Z ? x - minX : z - minZ;
    }

    int localZ(int x, int z) {
        return switch (back) {
            case NORTH -> minZ + MonumentPlan.LAST - z;
            case WEST -> minX + MonumentPlan.LAST - x;
            case EAST -> x - minX;
            default -> z - minZ;
        };
    }

    Direction side(int local) {
        if (local == MonumentPlan.BACK) return back;
        if (local == MonumentPlan.FRONT) return back.getOpposite();
        Direction right = back.getAxis() == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
        return local == MonumentPlan.RIGHT ? right : right.getOpposite();
    }

    public boolean covers(int x, int y, int z) {
        if (x < minX || z < minZ || x > minX + MonumentPlan.LAST || z > minZ + MonumentPlan.LAST)
            return false;
        return plan.get(localX(x, z), y - minY, localZ(x, z)) != MonumentPlan.KEEP;
    }
}
