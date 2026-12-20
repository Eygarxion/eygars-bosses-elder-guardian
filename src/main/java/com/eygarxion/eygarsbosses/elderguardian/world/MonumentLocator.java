package com.eygarxion.eygarsbosses.elderguardian.world;

import com.eygarxion.eygarsbosses.elderguardian.GuardianConfig;
import com.eygarxion.eygarsbosses.elderguardian.mixin.StructurePieceAccessor;

import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class MonumentLocator {
    private MonumentLocator() {}

    public static List<MonumentGuard.Mon> around(StructureManager sm, ChunkPos c) {
        List<MonumentGuard.Mon> out = new ArrayList<>();
        if (!GuardianConfig.b(GuardianConfig.MONUMENT, true)) return out;
        Map<StructureStart, Boolean> seen = new IdentityHashMap<>();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                List<StructureStart> starts;
                try {
                    starts =
                            sm.startsForStructure(
                                    new ChunkPos(c.x + dx, c.z + dz),
                                    s -> s.type() == StructureType.OCEAN_MONUMENT);
                } catch (RuntimeException e) {
                    continue;
                }
                for (StructureStart st : starts) {
                    if (!st.isValid() || seen.put(st, Boolean.TRUE) != null) continue;
                    for (StructurePiece p : st.getPieces()) {
                        if (p instanceof OceanMonumentPieces.MonumentBuilding) {
                            MonumentGuard.Mon m = of(p);
                            if (m != null) out.add(m);
                        }
                    }
                }
            }
        return out;
    }

    public static MonumentGuard.Mon of(StructurePiece piece) {
        BoundingBox grown = ((StructurePieceAccessor) piece).eygarsGuardian$box();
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
        return MonumentGuard.Mon.of(
                own.minX(),
                own.minY(),
                own.minZ(),
                own.maxX(),
                own.maxZ(),
                dirCode(piece.getOrientation()),
                lo,
                hi);
    }

    public static int dirCode(Direction d) {
        if (d == null) return -1;
        return switch (d) {
            case NORTH -> 0;
            case SOUTH -> 1;
            case WEST -> 2;
            case EAST -> 3;
            default -> -1;
        };
    }
}
