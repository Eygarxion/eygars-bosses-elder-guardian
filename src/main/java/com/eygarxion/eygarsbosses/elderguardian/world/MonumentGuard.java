package com.eygarxion.eygarsbosses.elderguardian.world;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps natural world generation out of the monument's own volume.
 *
 * While a chunk runs its FEATURES step it may write into its 8 neighbours, before or after they built their slice
 * of the monument (geodes, underwater magma, glow lichen hanging on stone that later becomes arena...). During that
 * step the monuments around the chunk are known; every world-gen write that lands on a cell the design owns
 * (MonumentShape.block != KEEP) is refused. The monument's own build is let through. Nothing runs outside world
 * generation, so player edits and loaded chunks are never touched.
 */
public final class MonumentGuard {
    private MonumentGuard() {}

    /** one monument: the temple's own 58x58 box, its orientation (0 N, 1 S, 2 W, 3 E, -1 none) and the local range built */
    public record Mon(int minX, int minY, int minZ, int maxX, int maxZ, int dir, int lo, int hi,
                      int wMinX, int wMinZ, int wMaxX, int wMaxZ, int wMinY, int wMaxY) {
        public static Mon of(int minX, int minY, int minZ, int maxX, int maxZ, int dir, int lo, int hi) {
            int[] a = toWorld(minX, minZ, maxX, maxZ, dir, lo, lo), b = toWorld(minX, minZ, maxX, maxZ, dir, hi, hi);
            return new Mon(minX, minY, minZ, maxX, maxZ, dir, lo, hi, Math.min(a[0], b[0]), Math.min(a[1], b[1]),
                    Math.max(a[0], b[0]), Math.max(a[1], b[1]), minY + MonumentShape.Y_MIN, minY + MonumentShape.Y_MAX);
        }
    }

    /** local (x, z) -> world (x, z); mirrors StructurePiece.getWorldX/Z on the temple's own box */
    public static int[] toWorld(int minX, int minZ, int maxX, int maxZ, int dir, int x, int z) {
        return switch (dir) {
            case 0 -> new int[]{minX + x, maxZ - z};
            case 1 -> new int[]{minX + x, minZ + z};
            case 2 -> new int[]{maxX - z, minZ + x};
            case 3 -> new int[]{minX + z, minZ + x};
            default -> new int[]{x, z};
        };
    }

    /** world (x, z) -> local (x, z), the exact inverse of toWorld */
    public static int[] toLocal(Mon m, int wx, int wz) {
        return switch (m.dir) {
            case 0 -> new int[]{wx - m.minX, m.maxZ - wz};
            case 1 -> new int[]{wx - m.minX, wz - m.minZ};
            case 2 -> new int[]{wz - m.minZ, m.maxX - wx};
            case 3 -> new int[]{wz - m.minZ, wx - m.minX};
            default -> new int[]{wx, wz};
        };
    }

    /** true if the design owns this world cell (the monument writes it) */
    public static boolean owns(Mon m, int wx, int wy, int wz) {
        if (wx < m.wMinX || wx > m.wMaxX || wz < m.wMinZ || wz > m.wMaxZ || wy < m.wMinY || wy > m.wMaxY) return false;
        int[] l = toLocal(m, wx, wz);
        if (l[0] < m.lo || l[0] > m.hi || l[1] < m.lo || l[1] > m.hi) return false;
        return MonumentShape.block(l[0], wy - m.minY, l[1]) != MonumentShape.KEEP;
    }

    // ---- per-thread world-gen context ------------------------------------------------------------------------

    private static final ThreadLocal<List<Mon>> ACTIVE = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> BUILDING = ThreadLocal.withInitial(() -> false);

    public static void begin(List<Mon> mons) { ACTIVE.set(mons.isEmpty() ? null : new ArrayList<>(mons)); }
    public static void end() { ACTIVE.remove(); }
    public static void building(boolean b) { BUILDING.set(b); }

    /** called for every world-gen block write: true = refuse it */
    public static boolean refuse(int wx, int wy, int wz) {
        List<Mon> mons = ACTIVE.get();
        if (mons == null || BUILDING.get()) return false;
        for (Mon m : mons) if (owns(m, wx, wy, wz)) return true;
        return false;
    }
}
