package com.eygarxion.eygarsbosses.elderguardian.world;

import com.eygarxion.eygarsbosses.elderguardian.GuardianConfig;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;

import java.util.HashSet;
import java.util.Set;

public final class MonumentLocator {
    private MonumentLocator() {}

    /** The monuments that something placed from this chunk could reach. */
    public static Set<Monument> around(StructureManager sm, ChunkPos c) {
        if (!GuardianConfig.b(GuardianConfig.MONUMENT, true)) return Set.of();
        Set<Monument> out = Set.of();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (StructureStart st :
                        sm.startsForStructure(
                                new ChunkPos(c.x + dx, c.z + dz),
                                s -> s.type() == StructureType.OCEAN_MONUMENT))
                    for (StructurePiece p : st.getPieces()) {
                        if (!(p instanceof OceanMonumentPieces.MonumentBuilding)) continue;
                        if (out.isEmpty()) out = new HashSet<>();
                        out.add(Monument.of(p));
                    }
        return out;
    }
}
