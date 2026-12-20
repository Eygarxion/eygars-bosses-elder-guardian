package com.eygarxion.eygarsbosses.elderguardian.world;

import java.util.ArrayList;
import java.util.List;

public final class MonumentGuard {
    private MonumentGuard() {}

    public record Mon(
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxZ,
            int dir,
            int lo,
            int hi,
            int wMinX,
            int wMinZ,
            int wMaxX,
            int wMaxZ,
            int wMinY,
            int wMaxY) {
        public static Mon of(
                int minX, int minY, int minZ, int maxX, int maxZ, int dir, int lo, int hi) {
            int[] a = toWorld(minX, minZ, maxX, maxZ, dir, lo, lo),
                    b = toWorld(minX, minZ, maxX, maxZ, dir, hi, hi);
            return new Mon(
                    minX,
                    minY,
                    minZ,
                    maxX,
                    maxZ,
                    dir,
                    lo,
                    hi,
                    Math.min(a[0], b[0]),
                    Math.min(a[1], b[1]),
                    Math.max(a[0], b[0]),
                    Math.max(a[1], b[1]),
                    minY + MonumentShape.Y_MIN,
                    minY + MonumentShape.Y_MAX);
        }
    }

    public static int[] toWorld(int minX, int minZ, int maxX, int maxZ, int dir, int x, int z) {
        return switch (dir) {
            case 0 -> new int[] {minX + x, maxZ - z};
            case 1 -> new int[] {minX + x, minZ + z};
            case 2 -> new int[] {maxX - z, minZ + x};
            case 3 -> new int[] {minX + z, minZ + x};
            default -> new int[] {x, z};
        };
    }

    public static int[] toLocal(Mon m, int wx, int wz) {
        return switch (m.dir) {
            case 0 -> new int[] {wx - m.minX, m.maxZ - wz};
            case 1 -> new int[] {wx - m.minX, wz - m.minZ};
            case 2 -> new int[] {wz - m.minZ, m.maxX - wx};
            case 3 -> new int[] {wz - m.minZ, wx - m.minX};
            default -> new int[] {wx, wz};
        };
    }

    public static boolean owns(Mon m, int wx, int wy, int wz) {
        if (wx < m.wMinX
                || wx > m.wMaxX
                || wz < m.wMinZ
                || wz > m.wMaxZ
                || wy < m.wMinY
                || wy > m.wMaxY) return false;
        int[] l = toLocal(m, wx, wz);
        if (l[0] < m.lo || l[0] > m.hi || l[1] < m.lo || l[1] > m.hi) return false;
        return MonumentShape.block(l[0], wy - m.minY, l[1]) != MonumentShape.KEEP;
    }

    // Chunks generate on several threads at once, so the monuments being built are tracked
    // per thread. BUILDING lets our own writes through while other features are stopped.
    private static final ThreadLocal<List<Mon>> ACTIVE = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> BUILDING = ThreadLocal.withInitial(() -> false);

    public static void begin(List<Mon> mons) {
        ACTIVE.set(mons.isEmpty() ? null : new ArrayList<>(mons));
    }

    public static void end() {
        ACTIVE.remove();
    }

    public static void building(boolean b) {
        BUILDING.set(b);
    }

    public static boolean refuse(int wx, int wy, int wz) {
        List<Mon> mons = ACTIVE.get();
        if (mons == null || BUILDING.get()) return false;
        for (Mon m : mons) if (owns(m, wx, wy, wz)) return true;
        return false;
    }
}
