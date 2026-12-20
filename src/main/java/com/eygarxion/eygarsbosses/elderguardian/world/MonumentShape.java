package com.eygarxion.eygarsbosses.elderguardian.world;

/**
 * The redesigned ocean monument as a pure function of local coordinates
 * (x, z in 0..57 like the vanilla footprint, y relative to the monument's base):
 * a stepped temple of three tiers over a great pillared hall, the treasure core
 * (the 8 gold blocks, sealed in dark prismarine), two sponge rooms, a penthouse -
 * with spine-shaped buttresses along its flanks and one amber eye over the gate (concept 03).
 * Under it all, reached through a lit opening just inside the gate, the Elder Guardian's
 * battle room (concept 04): an octagon 40 blocks across and 22 high, flooded, an eye set in
 * the floor, eight thick pillars from floor to ceiling (cover from the ultimate) and an open
 * swimming ring along the wall, with trident reliefs on the walls.
 */
public final class MonumentShape {
    private MonumentShape() {}

    public static final byte KEEP = 0, WATER = 1, PRIS = 2, BRICK = 3, DARK = 4, LANTERN = 5, GOLD = 6, SPONGE = 7, HONEY = 8, BLACK = 9, DARK_HONEY = 10, YELLOW = 11;
    public static final int SIZE = 58, Y_MIN = -74, Y_MAX = 23;
    public static final double CX = 28.5, CZ = 28.5;
    /** battle room: floor surface (solid) at ARENA_FLOOR, water from ARENA_FLOOR + 1 up to ARENA_TOP (66 blocks), ceiling above */
    public static final int ARENA_FLOOR = -70, ARENA_TOP = -4;
    /** octagon inradius of the room (120 across), wall thickness */
    public static final double ARENA_R = 60.0, WALL = 3.2;
    /** cover pillars, floor to ceiling: {ring radius, count, half width, angle offset deg} */
    /** one ring only (the old inner ring stood on the floor's eye): just outside the eye and its dark rim, so the whole
     *  eye is seen from above and the middle is open */
    static final double[][] PILLARS = {{34.0, 16, 4.5, 11.25}};
    /** local x / z range the room needs beyond the temple's 58 x 58 footprint */
    public static final int LO = -36, HI = 93;
    /** the structure piece's box is grown by this much (sideways / downwards) so every chunk of the room is built */
    public static final int GROW_XZ = 36, GROW_DOWN = 76;
    /** where the boss floats (local): centre of the arena, well above the floor */
    public static final int BOSS_X = 28, BOSS_Y = -50, BOSS_Z = 28;
    /** the way down: an opening in the hall floor just inside the gate, straight into the room's outer ring */
    static boolean descent(int x, int z) { return in(x, 26, 31) && in(z, 8, 11); }

    // tiers: {lo, hi (inclusive, x and z), y0, y1 (inclusive)}
    static final int[][] TIER = {{4, 53, 1, 7}, {10, 47, 8, 13}, {16, 41, 14, 18}, {22, 35, 19, 21}};

    static boolean in(int v, int lo, int hi) { return v >= lo && v <= hi; }

    static int h(int x, int z) {
        int n = x * 73428767 ^ z * 912931;
        n = (n ^ (n >>> 13)) * 1274126177;
        return (n ^ (n >>> 16)) & 0x7fffffff;
    }

    public static byte block(int x, int y, int z) {
        if (y < Y_MIN || y > Y_MAX) return KEEP;
        if (y < 0) return x < LO || z < LO || x > HI || z > HI ? KEEP : arena(x, y, z);
        if (x < 0 || z < 0 || x >= SIZE || z >= SIZE) return KEEP;
        if (y == 0) {
            if (descent(x, z)) return WATER;
            if (in(x, 25, 32) && in(z, 7, 12)) return LANTERN;                    // lit rim of the way down
            int e = Math.min(Math.min(x, z), Math.min(SIZE - 1 - x, SIZE - 1 - z));
            if (e == 0 || e == 3) return DARK;
            if (in(x, 25, 32) && in(z, 25, 32)) return DARK;
            return ((x / 2 + z / 2) & 1) == 0 ? BRICK : PRIS;
        }
        byte ex = exterior(x, y, z);
        if (ex != KEEP) return ex;
        // corner towers on the base plate
        for (int cxk = 0; cxk < 2; cxk++) for (int czk = 0; czk < 2; czk++) {
            int tx = cxk == 0 ? 0 : 53, tz = czk == 0 ? 0 : 53;
            if (in(x, tx, tx + 4) && in(z, tz, tz + 4)) {
                int dx = x - tx - 2, dz = z - tz - 2;
                int r = Math.max(Math.abs(dx), Math.abs(dz));
                if (y <= 9) return r == 2 ? (((y % 4) == 0 || (Math.abs(dx) == 2 && Math.abs(dz) == 2)) ? DARK : BRICK) : (r == 0 && y == 9 ? LANTERN : (r <= 1 ? PRIS : BRICK));
                if (y == 10) return r <= 1 ? DARK : KEEP;
                if (y == 11) return r == 0 ? LANTERN : KEEP;
                return KEEP;
            }
        }
        for (int i = 0; i < TIER.length; i++) {
            int lo = TIER[i][0], hi = TIER[i][1], y0 = TIER[i][2], y1 = TIER[i][3];
            if (!in(x, lo, hi) || !in(z, lo, hi) || y < y0 || y > y1) continue;
            int e = Math.min(Math.min(x - lo, z - lo), Math.min(hi - x, hi - z));     // distance from this tier's outer face
            boolean roof = y == y1;
            boolean underNext = i + 1 < TIER.length && in(x, TIER[i + 1][0], TIER[i + 1][1]) && in(z, TIER[i + 1][0], TIER[i + 1][1]);
            if (i == 3) {
                // crown: solid, lantern core, pinnacle above
                if (in(x, 27, 30) && in(z, 27, 30) && y == 20) return LANTERN;
                return e == 0 ? DARK : BRICK;
            }
            if (e <= 1) return wall(i, x, y, z, lo, hi, y0, y1, e);
            if (roof) {
                if (!underNext) return ((x + z) % 4 == 0) ? DARK : BRICK;           // open terrace
                // floor of the next tier: swim-holes in the four quarters
                int qx = Math.abs(x - 28) - (i == 0 ? 11 : 7), qz = Math.abs(z - 28) - (i == 0 ? 11 : 7);
                if (in(qx, 0, 2) && in(qz, 0, 2) && (x < 28 ? qx >= 0 : true)) return WATER;
                return BRICK;
            }
            return interior(i, x, y, z, y0);
        }
        // pinnacle
        if (y == 22 && in(x, 27, 30) && in(z, 27, 30)) return (in(x, 28, 29) && in(z, 28, 29)) ? LANTERN : DARK;
        if (y == 23 && in(x, 28, 29) && in(z, 28, 29)) return DARK;
        // terrace battlements on top of each tier's outer wall
        for (int i = 0; i < 3; i++) {
            int lo = TIER[i][0], hi = TIER[i][1];
            if (y == TIER[i][3] + 1 && in(x, lo, hi) && in(z, lo, hi)) {
                int e = Math.min(Math.min(x - lo, z - lo), Math.min(hi - x, hi - z));
                if (e == 0) {
                    int along = (x == lo || x == hi) ? z : x;
                    boolean corner = (x == lo || x == hi) && (z == lo || z == hi);
                    if (corner) return LANTERN;
                    return (along - lo) % 3 == 0 ? DARK : KEEP;
                }
            }
        }
        return KEEP;
    }

    /** outer walls: dark columns every 6 blocks, lantern windows between them, the gate in the front */
    static byte wall(int i, int x, int y, int z, int lo, int hi, int y0, int y1, int e) {
        // the amber eye over the gate (front face of the second tier): honeycomb iris, black slit, dark lids
        if (i == 1 && z == lo && e == 0) {
            double ex = (x + 0.5 - CX) / 5.6, ey = (y + 0.5 - 11.0) / 2.4;
            double d = ex * ex + ey * ey;
            if (d <= 1.0) return Math.abs(x + 0.5 - CX) <= 0.6 ? BLACK : HONEY;
            if (d <= 1.7) return DARK;
        }
        boolean onX = (z - lo == e) || (hi - z == e);
        int along = (onX && !((x - lo == e) || (hi - x == e))) ? x : z;
        boolean corner = ((x - lo <= 1) || (hi - x <= 1)) && ((z - lo <= 1) || (hi - z <= 1));
        // the gate (front face of the first tier) and its mirror at the back
        if (i == 0 && in(x, 26, 31) && in(y, 1, 5) && (z <= lo + 1 || z >= hi - 1)) return WATER;
        if (i == 0 && in(x, 25, 32) && in(y, 1, 6) && (z == lo || z == hi)) return DARK;
        if (corner) return DARK;
        int k = (along - lo) % 6;
        if (e == 0) {
            if (k == 0) return DARK;
            if (y == y1) return DARK;
            if (k == 3 && y == y0 + (y1 - y0) / 2) return LANTERN;
            return (y == y0) ? PRIS : BRICK;
        }
        return BRICK;
    }

    static byte interior(int i, int x, int y, int z, int y0) {
        if (i == 0) {
            // ---- the great hall
            if (descent(x, z)) return WATER;
            if (in(x, 26, 31) && in(z, 26, 31) && y == 1) return ((x + z) & 1) == 0 ? DARK : LANTERN;      // dais under the core
            // sponge rooms in the two back corners (ceiling packed with wet sponge)
            for (int sgn = 0; sgn < 2; sgn++) {
                int rx0 = sgn == 0 ? 6 : 41, rx1 = rx0 + 10, rz0 = 41, rz1 = 51;
                if (in(x, rx0 - 1, rx1 + 1) && in(z, rz0 - 1, rz1)) {
                    boolean wallHere = x == rx0 - 1 || x == rx1 + 1 || z == rz0 - 1;
                    if (wallHere) {
                        boolean door = z == rz0 - 1 && in(x, rx0 + 4, rx0 + 6) && y <= 3;
                        if (door) return WATER;
                        if ((x == rx0 - 1 && x < 6) || (x == rx1 + 1 && x > 51)) return WATER;
                        return y == 3 && (x + z) % 4 == 0 ? LANTERN : BRICK;
                    }
                    if (y == 6 && in(x, rx0 + 2, rx1 - 2) && in(z, rz0 + 2, rz1 - 3)) return SPONGE;
                    if (y == 1 && ((x + z) & 1) == 0) return DARK;
                    return WATER;
                }
            }
            // pillars on a grid, lantern bands
            if ((x - 6) % 9 == 4 && (z - 6) % 9 == 4 && !(in(x, 22, 35) && in(z, 22, 35))) return y == 3 ? LANTERN : (y == 1 || y == 6 ? DARK : BRICK);
            // dark ring around the shaft with four lantern posts
            if (in(x, 24, 33) && in(z, 24, 33) && y <= 2) {
                boolean cornerPost = (x == 24 || x == 33) && (z == 24 || z == 33);
                if (cornerPost) return y == 2 ? LANTERN : DARK;
            }
            return WATER;
        }
        if (i == 1) {
            // ---- the treasure core: 8 gold blocks sealed in dark prismarine, on a pedestal, lit from four sides
            if (in(x, 27, 30) && in(z, 27, 30)) {
                if (y == 8) return DARK;
                if (in(y, 9, 12)) {
                    if (in(x, 28, 29) && in(z, 28, 29) && in(y, 10, 11)) return GOLD;
                    return DARK;
                }
            }
            if (y == 8 && in(x, 25, 32) && in(z, 25, 32)) return ((x + z) & 1) == 0 ? DARK : PRIS;
            if ((x == 25 || x == 32) && (z == 25 || z == 32)) return y == 10 ? LANTERN : BRICK;       // four posts round the core
            if ((x - 12) % 8 == 3 && (z - 12) % 8 == 3 && !(in(x, 22, 35) && in(z, 22, 35))) return y == 10 ? LANTERN : BRICK;
            return WATER;
        }
        // ---- penthouse
        if ((x == 19 || x == 38) && (z == 19 || z == 38)) return y == 16 ? LANTERN : DARK;
        if (y == 14 && in(x, 26, 31) && in(z, 26, 31)) return ((x + z) & 1) == 0 ? DARK : LANTERN;
        return WATER;
    }

    /** outside features: gate pylons, a lantern path to the gate, spine buttresses leaning out from the flanks */
    static byte exterior(int x, int y, int z) {
        // two pylons flanking the gate, lantern caps
        for (int px : new int[]{22, 33}) {
            if (in(x, px, px + 2) && in(z, 0, 2) && in(y, 1, 10)) {
                if (y == 10) return x == px + 1 && z == 1 ? LANTERN : KEEP;
                boolean edge = (x == px || x == px + 2) && (z == 0 || z == 2);
                return y == 9 ? LANTERN : edge || y == 1 ? DARK : BRICK;
            }
        }
        // spine buttresses: three per flank, leaning out and up from the second tier like the boss's own spines
        if (y >= 8 && y <= 16) {
            for (int side = 0; side < 2; side++) {
                for (int zk : new int[]{15, 27, 39}) {
                    if (!in(z, zk, zk + 1)) continue;
                    int t = y - 8;                                  // 0..8
                    int base = side == 0 ? 9 : 48;
                    int out = (int) Math.round(t * 0.65);
                    int x0 = side == 0 ? base - out - 1 : base + out;
                    if (in(x, x0, x0 + 1)) {
                        if (t == 8) return LANTERN;
                        return t % 3 == 0 ? DARK : BRICK;
                    }
                }
            }
        }
        return KEEP;
    }

    static double oct(double dx, double dz) {
        double ax = Math.abs(dx), az = Math.abs(dz);
        return Math.max(Math.max(ax, az), (ax + az) * 0.70710678);
    }

    /** the battle room under the monument */
    static byte arena(int x, int y, int z) {
        double dx = x + 0.5 - CX, dz = z + 0.5 - CZ;
        double o = oct(dx, dz);
        if (o > ARENA_R + WALL) return KEEP;
        if (y < ARENA_FLOOR) return y < ARENA_FLOOR - 3 ? KEEP : BRICK;
        if (y > ARENA_TOP) {
            // ceiling slab; the way down opens through it; a lantern grid below
            if (descent(x, z)) return WATER;
            if (o < ARENA_R && y == ARENA_TOP + 1 && Math.floorMod(x - 4, 9) == 0 && Math.floorMod(z - 4, 9) == 0) return LANTERN;
            return o >= ARENA_R ? BRICK : (y == ARENA_TOP + 1 ? PRIS : BRICK);
        }
        if (o >= ARENA_R) {
            // wall: dark ribs at the octagon's corners and twice along each face, banded, trident reliefs on four faces
            if (o >= ARENA_R + 1.2) return Math.floorMod(y, 6) == 0 ? PRIS : BRICK;
            double ang = Math.toDegrees(Math.atan2(dz, dx));
            double a = ((ang + 22.5) % 45 + 45) % 45;
            if (a < 0.9 || a > 44.1 || Math.abs(a - 15) < 0.6 || Math.abs(a - 30) < 0.6) return DARK;
            if (y == ARENA_FLOOR + 1 || y == ARENA_TOP || y == -37) return DARK;
            byte tr = trident(dx, dz, y);
            if (tr != KEEP) return tr;
            if ((y == -20 || y == -54) && Math.abs(a - 22.5) < 1.2) return LANTERN;
            return Math.floorMod(y, 7) == 0 ? PRIS : BRICK;
        }
        if (y == ARENA_FLOOR) return floor(dx, dz, o);
        // cover pillars, floor to ceiling: two rings, staggered
        for (double[] ring : PILLARS) {
            int n = (int) ring[1];
            for (int k = 0; k < n; k++) {
                double pa = Math.toRadians(ring[3] + 360.0 / n * k);
                double px = Math.cos(pa) * ring[0], pz = Math.sin(pa) * ring[0];
                double po = oct(dx - px, dz - pz);
                double hw = ring[2];
                if (po < hw) {
                    if ((y == -20 || y == -37 || y == -54) ) return po < hw - 0.9 ? BRICK : LANTERN;   // lit bands to find them by
                    if (y <= ARENA_FLOOR + 2 || y >= ARENA_TOP - 2) return DARK;
                    return Math.floorMod(y, 5) == 0 ? PRIS : (po < hw - 1.2 ? BRICK : (Math.floorMod(y, 10) < 5 ? BRICK : PRIS));
                }
                if (po < hw + 1.2 && (y <= ARENA_FLOOR + 2 || y >= ARENA_TOP - 2)) return DARK;     // base and capital
            }
        }
        return WATER;
    }

    /** the floor: a great amber eye in the middle, ringed by dark and pale bands, lanterns on the axes */
    static byte floor(double dx, double dz, double o) {
        double e = (dx / 26.0) * (dx / 26.0) + (dz / 13.5) * (dz / 13.5);
        if (e <= 1.0) {
            if (Math.abs(dx) <= 2.2 && Math.abs(dz) <= 11.5 - Math.abs(dx) * 0.6) return BLACK;           // the slit
            return e > 0.8 ? DARK_HONEY : YELLOW;
        }
        if (e <= 1.25) return DARK;
        double dia = Math.abs(dx) / 39.0 + Math.abs(dz) / 27.0;
        if (Math.abs(dia - 1.0) < 0.025) return BRICK;
        if (Math.abs(o - 34.0) < 0.9) return DARK;
        if (Math.abs(o - 52.0) < 0.9) return DARK;
        if ((Math.abs(o - 34.0) < 2.5 || Math.abs(o - 52.0) < 2.5) && (Math.abs(dx) < 1.0 || Math.abs(dz) < 1.0)) return LANTERN;
        int cx = (int) Math.floor(dx / 3), cz = (int) Math.floor(dz / 3);
        return ((cx + cz) & 1) == 0 ? PRIS : BRICK;
    }

    /** a trident in relief on the wall faces east, west, south and north (three times the old size) */
    static byte trident(double dx, double dz, int y) {
        double u;
        if (Math.abs(dx) > Math.abs(dz) * 2.2) u = dz;
        else if (Math.abs(dz) > Math.abs(dx) * 2.2) u = dx;
        else return KEEP;
        double au = Math.abs(u);
        if (au < 1.5 && y >= -62 && y <= -22) return DARK;                    // shaft
        if (y >= -26 && y <= -24 && au < 9.0) return DARK;                    // cross bar
        if (au > 7.0 && au < 9.0 && y >= -26 && y <= -14) return y >= -15 ? LANTERN : DARK;   // side prongs
        if (au < 1.5 && y > -22 && y <= -9) return y >= -10 ? LANTERN : DARK; // centre prong
        return KEEP;
    }
}
