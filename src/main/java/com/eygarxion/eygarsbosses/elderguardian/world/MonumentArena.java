package com.eygarxion.eygarsbosses.elderguardian.world;

import static com.eygarxion.eygarsbosses.elderguardian.world.MonumentPlan.*;

/**
 * The room of the boss: an octagon under the temple with a vault as roof. The middle stays empty
 * for claws and tail, there are straight lanes for its dash between the pillars, and whoever stands
 * behind one of them is safe from the beam and from the light it raises at the end.
 */
final class MonumentArena {
    static final int PAVING = -32, TOP = -4;
    static final double RADIUS = 26, OUTER = 29;

    /** One of the pillars, the others are mirrored. */
    private static final double PILLAR_A = 14.5, PILLAR_B = 6.5;

    private final MonumentPlan p;

    MonumentArena(MonumentPlan p) {
        this.p = p;
    }

    void build() {
        for (int z = 0; z < SIZE; z++)
            for (int x = 0; x < SIZE; x++) {
                double dx = x - 28.5, dz = z - 28.5, o = octagon(dx, dz);
                if (o > OUTER) continue;
                int top = o < RADIUS ? vault(o) : LOW;
                for (int y = LOW; y < 0; y++) {
                    int b = y > PAVING && y <= top ? WATER : BRICK;
                    if (o >= RADIUS) b = wall(dx, dz, o, y);
                    else if (y == PAVING) b = paving(dx, dz, o);
                    else if (y == top + 1 && b == BRICK) b = ceiling(dx, dz, o);
                    p.set(x, y, z, b);
                }
            }
        for (int s : new int[] {-1, 1})
            for (int t : new int[] {-1, 1}) {
                pillar(28.5 + s * PILLAR_A, 28.5 + t * PILLAR_B);
                pillar(28.5 + s * PILLAR_B, 28.5 + t * PILLAR_A);
            }
        dais();
        p.box(26, TOP, 26, 31, 0, 31, WATER);
    }

    static double octagon(double dx, double dz) {
        double ax = Math.abs(dx), az = Math.abs(dz);
        return Math.max(Math.max(ax, az), (ax + az) * Math.sqrt(0.5));
    }

    /** Highest free block. */
    private static int vault(double o) {
        double k = Math.max(0, o - 8);
        return TOP - (int) (k * k / 34);
    }

    /** How far this point is from the middle of the side of the octagon it belongs to. */
    private static double along(double dx, double dz) {
        double ax = Math.abs(dx), az = Math.abs(dz);
        if (Math.max(ax, az) >= (ax + az) * Math.sqrt(0.5)) return Math.min(ax, az);
        return Math.abs(ax - az) * Math.sqrt(0.5);
    }

    private int wall(double dx, double dz, double o, int y) {
        double t = along(dx, dz);
        boolean edge = t > o * 0.4142 - 1.1;
        if (o > OUTER - 1.2) {
            boolean arch = t < 8 && y < -4 - Math.max(0, t - 3) * 0.7 && y > -20;
            boolean rim = !arch && t < 9 && y < -3 - Math.max(0, t - 4) * 0.7 && y > -20;
            return edge || rim || y == -20 || y == -3 ? DARK : arch ? ROUGH : BRICK;
        }
        if (y <= PAVING || y > -12) return BRICK;
        // a tall niche in every side with the sign of the guardian in it
        boolean niche = t < 6 && y < -13 - Math.max(0, t - 2) * 0.8;
        if (niche && o < RADIUS + 1.2) return WATER;
        if (niche) return sign(t, y);
        if (edge) return y == -24 || y == -17 ? LANTERN : DARK;
        if (t < 7 && y < -12 - Math.max(0, t - 3) * 0.8) return DARK;
        return y == PAVING + 1 || y == -12 ? DARK : BRICK;
    }

    private static int sign(double t, int y) {
        if (t < 1 && y < -16) return DARK;
        if (t < 1 && y < -14) return LANTERN;
        if (t < 4.2 && (y == -22 || y == -23)) return DARK;
        if (t > 3 && t < 4.2 && y > -22 && y < -18) return y == -19 ? LANTERN : DARK;
        return ROUGH;
    }

    private static int ceiling(double dx, double dz, double o) {
        double a = angle(dx, dz);
        // ribs that run to the corners of the octagon
        if (Math.abs(a % 45 - 22.5) < 60 / Math.max(4, o)) return o > 9 && o < 10 ? LANTERN : DARK;
        int ring = (int) o % 6;
        if (ring == 0) return DARK;
        return ring == 3 && (int) (a / 15) % 3 == 1 ? LANTERN : ROUGH;
    }

    private static int paving(double dx, double dz, double o) {
        double a = angle(dx, dz);
        if (o > 24.8 || Math.hypot(dx, dz) <= 12) return DARK;
        if (Math.abs(o - 20.5) < 0.6) return (int) (a / 11.25) % 4 == 2 ? LANTERN : DARK;
        return (int) (a / 22.5) % 2 == 0 ? BRICK : ROUGH;
    }

    private void pillar(double cx, double cz) {
        int x = (int) cx, z = (int) cz, top = vault(octagon(cx - 28.5, cz - 28.5));
        for (int dz = -3; dz <= 3; dz++)
            for (int dx = -3; dx <= 3; dx++) {
                int m = Math.abs(dx) + Math.abs(dz), n = Math.max(Math.abs(dx), Math.abs(dz));
                if (m > 4) continue;
                if (n == 3 || m == 4) {
                    p.set(x + dx, PAVING + 1, z + dz, DARK);
                    p.set(x + dx, PAVING + 2, z + dz, stair(DARK, inward(dx, dz), false));
                    p.set(x + dx, top, z + dz, DARK);
                    p.set(x + dx, top - 1, z + dz, stair(DARK, inward(dx, dz), true));
                    continue;
                }
                for (int y = PAVING + 1; y <= TOP; y++) {
                    if (p.get(x + dx, y, z + dz) != WATER) continue;
                    boolean light = (y - PAVING) % 7 == 0 && y < PAVING + 28 && n == 2 && m == 2;
                    p.set(x + dx, y, z + dz, m == 3 ? DARK : light ? LANTERN : BRICK);
                }
            }
    }

    /** The guardian comes down here to raise its light. */
    private void dais() {
        for (int z = 17; z <= LAST - 17; z++)
            for (int x = 17; x <= LAST - 17; x++) {
                double dx = x - 28.5, dz = z - 28.5, r = Math.hypot(dx, dz);
                if (r > 11) continue;
                p.set(
                        x,
                        PAVING + 1,
                        z,
                        r > 10 ? stair(DARK, inward(dx, dz), false) : mosaic(dx, dz));
            }
    }

    private static int mosaic(double dx, double dz) {
        if (Math.abs(dx) < 1.1 - Math.abs(dz) * 0.1 && Math.abs(dz) < 4.2) return BLACK;
        double e = Math.hypot(dx / 9, dz / 5);
        if (e <= 0.5) return YELLOW;
        if (e <= 0.72) return HONEY;
        if (e <= 1) return ORANGE;
        if (e <= 1.18) return DARK;
        return (int) (angle(dx, dz) / 15) % 2 == 0 ? BRICK : ROUGH;
    }
}
