package com.eygarxion.eygarsbosses.elderguardian.world;

import static com.eygarxion.eygarsbosses.elderguardian.world.MonumentPlan.*;

import com.eygarxion.eygarsbosses.elderguardian.world.MonumentPlan.Wall;

/** Everything of the monument that can be seen from outside. */
final class MonumentTemple {
    /** The walls between the rooms, both ways. */
    static final int[] LINE = {6, 15, 24, 33, 42, 51};

    static final int STOREY = 5;

    private final MonumentPlan p;

    MonumentTemple(MonumentPlan p) {
        this.p = p;
    }

    /** Two storeys below the dome: the lower one is square, the upper one a cross. */
    static boolean room(int c, int r, int l) {
        if (c < 0 || r < 0 || l < 0 || c > 4 || r > 4 || l > 1) return false;
        if (c == 2 && r == 0) return false; // the gate
        return l == 0 || (c > 0 && c < 4) || (r > 0 && r < 4);
    }

    void build() {
        platform();
        for (int l = 0; l < 2; l++)
            for (int r = 0; r < 5; r++)
                for (int c = 0; c < 5; c++) if (room(c, r, l)) shell(c, r, l);
        for (int l = 0; l < 2; l++)
            for (int r = 0; r < 5; r++)
                for (int c = 0; c < 5; c++)
                    if (room(c, r, l)) for (int s = 0; s < 4; s++) bay(s, c, r, l);
        for (int x : new int[] {10, LAST - 10})
            for (int z : new int[] {10, LAST - 10}) turret(x, z);
        dome();
        gate();
        for (int x : new int[] {18, LAST - 18}) obelisk(x, 2);
    }

    private void platform() {
        p.box(0, 1, 0, LAST, HIGH, LAST, WATER);
        for (int z = 0; z < SIZE; z++)
            for (int x = 0; x < SIZE; x++) {
                int e = Math.min(Math.min(x, z), Math.min(LAST - x, LAST - z));
                p.set(x, 0, z, e == 0 || e == 4 ? DARK : (x + z) % 5 == 0 && e < 4 ? ROUGH : BRICK);
                p.set(x, -1, z, BRICK);
            }
        for (int s = 0; s < 4; s++) {
            Wall w = new Wall(p, s, s == RIGHT || s == BACK ? LAST : 0);
            for (int a = 0; a < SIZE; a++) {
                w.stair(a, -1, 0, DARK, 2, true);
                if (s == FRONT && a > 24 && a < 33) continue;
                boolean post = a % 8 == 0 && a < 29 || (LAST - a) % 8 == 0 && a > 28;
                w.put(a, 1, 0, post ? BRICK : POST);
                if (post) w.put(a, 2, 0, LANTERN);
            }
        }
    }

    private void shell(int c, int r, int l) {
        int x = LINE[c], y = l * STOREY, z = LINE[r];
        p.box(x, y, z, x + 9, y + STOREY, z + 9, BRICK);
        p.box(x + 1, y + 1, z + 1, x + 8, y + STOREY - 1, z + 8, WATER);
    }

    /** Is this column part of a room (walls included) on that storey? */
    private static boolean covered(int x, int z, int l) {
        for (int r = 0; r < 5; r++)
            for (int c = 0; c < 5; c++)
                if (room(c, r, l)
                        && x >= LINE[c]
                        && x <= LINE[c + 1]
                        && z >= LINE[r]
                        && z <= LINE[r + 1]) return true;
        return false;
    }

    /** One bay of the arcade that runs around every storey: pillar, arch, pillar, arch, pillar. */
    private void bay(int s, int c, int r, int l) {
        int nc = c + (s == RIGHT ? 1 : s == LEFT ? -1 : 0),
                nr = r + (s == BACK ? 1 : s == FRONT ? -1 : 0);
        if (room(nc, nr, l) || (nc == 2 && nr == 0)) return;
        int plane, a;
        switch (s) {
            case FRONT -> {
                plane = LINE[r];
                a = LINE[c];
            }
            case RIGHT -> {
                plane = LINE[c + 1];
                a = LINE[r];
            }
            case BACK -> {
                plane = LINE[r + 1];
                a = LAST - LINE[c + 1];
            }
            default -> {
                plane = LINE[c];
                a = LAST - LINE[r + 1];
            }
        }
        Wall w = new Wall(p, s, plane);
        int y = l * STOREY;
        for (int i = y + 1; i < y + STOREY; i++) {
            for (int k : new int[] {0, 9}) w.put(a + k, i, 1, DARK);
            for (int k : new int[] {1, 4, 5, 8}) w.put(a + k, i, 1, BRICK);
            for (int k : new int[] {2, 3, 6, 7}) w.put(a + k, i, 0, ROUGH);
        }
        for (int k : new int[] {2, 6}) {
            w.stair(a + k, y + 4, 1, BRICK, 3, true);
            w.stair(a + k + 1, y + 4, 1, BRICK, 1, true);
            if (l == 0) for (int i = 0; i < 2; i++) w.stair(a + k + i, 1, 1, DARK, 2, false);
        }
        if (l == 1) for (int k : new int[] {4, 5}) w.put(a + k, y + 3, 1, LANTERN);
        boolean windows = (c * 7 + r * 3 + l * 5 + s) % 4 != 0;
        for (int i = y + 2; windows && i < y + 4; i++)
            for (int k : new int[] {2, 3, 6, 7}) w.put(a + k, i, 0, POST);
        boolean roof = l == 1 || !room(c, r, 1);
        for (int k = -1; k <= 10; k++) {
            boolean corner = k < 0 || k > 9, post = corner || k == 0 || k == 9;
            if (covered(w.x(a + k, 1), w.z(a + k, 1), l)) continue;
            if (corner && covered(w.x(a + k, 0), w.z(a + k, 0), l)) continue; // the wall goes on
            for (int i = y + 1; corner && i < y + STOREY; i++) w.put(a + k, i, 1, DARK);
            w.put(a + k, y + STOREY, 1, DARK);
            if (!roof) continue;
            w.stair(a + k, y + STOREY, 2, DARK, 2, true);
            w.put(a + k, y + STOREY + 1, 1, post ? BRICK : POST);
            if (post) w.put(a + k, y + STOREY + 2, 1, corner ? LANTERN : slab(DARK, false));
            if (corner) w.stair(k < 0 ? a - 2 : a + 11, y + STOREY, 2, DARK, 2, true);
        }
    }

    private void turret(int cx, int cz) {
        for (int dz = -4; dz <= 4; dz++)
            for (int dx = -4; dx <= 4; dx++) {
                int x = cx + dx,
                        z = cz + dz,
                        m = Math.abs(dx) + Math.abs(dz),
                        n = Math.max(Math.abs(dx), Math.abs(dz));
                if (n == 4) {
                    if (m < 7) p.set(x, 11, z, stair(DARK, inward(dx, dz), true));
                    continue;
                }
                if (m > 4) {
                    if (m == 5) p.set(x, 11, z, stair(DARK, inward(dx, dz), true));
                    continue;
                }
                boolean rim = m == 4 || n == 3;
                p.set(x, 6, z, rim ? DARK : BRICK);
                p.set(x, 11, z, DARK);
                if (!rim) continue;
                if (m == 4) for (int y = 7; y < 11; y++) p.set(x, y, z, y == 10 ? DARK : BRICK);
                else {
                    p.set(x, 7, z, POST);
                    p.set(x, 10, z, slab(BRICK, true));
                }
            }
        for (int y = 7; y < 11; y++) p.set(cx, y, cz, y == 8 || y == 9 ? LANTERN : DARK);
        cone(cx, cz, 12, 3);
        p.set(cx, 16, cz, POST);
        p.set(cx, 17, cz, LANTERN);
        p.set(cx, 18, cz, POST);
    }

    private void cone(int cx, int cz, int y, int n) {
        for (; n >= 0; n--, y++)
            for (int dz = -n; dz <= n; dz++)
                for (int dx = -n; dx <= n; dx++) {
                    int m = Math.abs(dx) + Math.abs(dz);
                    if (n > 1 && m > n + 1) continue;
                    boolean rim = Math.max(Math.abs(dx), Math.abs(dz)) == n || m == n + 1;
                    p.set(
                            cx + dx,
                            y,
                            cz + dz,
                            n > 0 && rim ? stair(DARK, inward(dx, dz), false) : DARK);
                }
    }

    private static final int ROOF = 2 * STOREY;

    /** Over the hall with the gold: a low round wall with windows, the shell on top of it. */
    private void dome() {
        for (int z = 0; z < SIZE; z++)
            for (int x = 0; x < SIZE; x++) {
                double dx = x - 28.5, dz = z - 28.5, r = Math.hypot(dx, dz), a = angle(dx, dz);
                if (r > 15) continue;
                boolean post = Math.abs(a % 22.5 - 11.25) < 40 / Math.max(6, r) - 1.2;
                for (int y = ROOF + 1; y < ROOF + 4 && r < 13.2; y++)
                    p.set(x, y, z, r < 12 ? WATER : post ? DARK : y == ROOF + 1 ? BRICK : POST);
                int stone = r > 4 && Math.abs(a % 45 - 22.5) < 55 / r ? BRICK : DARK;
                for (int y = ROOF + 4; y <= HIGH; y++) {
                    double out = shell(13.4, 9.6, y);
                    if (r > out) continue;
                    boolean step = y > ROOF + 6 && r > out - 1 && r > shell(13.4, 9.6, y + 1);
                    if (r < shell(12, 8.3, y)) p.set(x, y, z, WATER);
                    else p.set(x, y, z, step ? stair(stone, inward(dx, dz), false) : stone);
                }
                if (r > 13.2 && r < 14.4) p.set(x, ROOF + 4, z, stair(DARK, inward(dx, dz), true));
                if (r > 6 && r < 7.2) p.set(x, HIGH - 2, z, LANTERN);
            }
        p.box(28, HIGH, 28, 29, HIGH, 29, LANTERN);
        for (int s : new int[] {-1, 1})
            for (int t : new int[] {-1, 1}) {
                pier(28.5 + s * 15.5, 28.5 + t * 6.5);
                pier(28.5 + s * 6.5, 28.5 + t * 15.5);
            }
    }

    private static double shell(double wide, double high, int y) {
        double k = (y - ROOF - 3) / high;
        return k >= 1 ? 0 : wide * Math.sqrt(1 - k * k);
    }

    private void pier(double cx, double cz) {
        int x = (int) cx, z = (int) cz;
        p.box(x - 1, ROOF + 1, z - 1, x + 1, ROOF + 1, z + 1, DARK);
        p.box(x, ROOF + 2, z, x, ROOF + 5, z, BRICK);
        for (int s = 0; s < 4; s++) {
            int dx = s == RIGHT ? 1 : s == LEFT ? -1 : 0, dz = s == BACK ? 1 : s == FRONT ? -1 : 0;
            p.box(x + dx, ROOF + 2, z + dz, x + dx, ROOF + 4, z + dz, BRICK);
            p.set(x + dx, ROOF + 5, z + dz, stair(DARK, s + 2, false));
        }
        p.set(x, ROOF + 6, z, POST);
        p.set(x, ROOF + 7, z, LANTERN);
    }

    /**
     * Highest free block of the vault over the way to the gate, by the distance from its middle.
     */
    private static final int[] VAULT = {11, 10, 9, 7};

    private void gate() {
        p.box(20, 1, 4, 37, 14, 5, BRICK);
        p.box(23, 1, 6, 34, 13, 14, BRICK);
        for (int x = 25; x <= 32; x++) {
            int k = x < 29 ? 28 - x : x - 29, out = x < 29 ? LEFT : RIGHT;
            for (int z = 4; z <= 14; z++) {
                boolean rib = z == 4 || z == 5 || z == 9 || z == 14;
                p.box(x, 1, z, x, VAULT[k], z, WATER);
                p.set(
                        x,
                        VAULT[k] + 1,
                        z,
                        k == 0 ? (rib ? DARK : BRICK) : stair(rib ? DARK : BRICK, out, true));
                if (rib) p.set(x, VAULT[k] + 2, z, DARK);
            }
        }
        for (int y = 1; y <= 14; y++)
            for (int x : new int[] {20, 37}) p.box(x, y, 3, x, y, 5, DARK);
        for (int y = 1; y < 10; y++) for (int x : new int[] {24, 33}) p.box(x, y, 4, x, y, 5, DARK);
        p.box(20, 14, 3, 37, 14, 5, DARK);
        for (int x : new int[] {22, 34}) {
            p.box(x, 11, 4, x + 1, 12, 4, LANTERN);
            for (int y : new int[] {3, 7}) p.box(x, y, 4, x + 1, y + 1, 4, ROUGH);
        }
        for (int x = 20; x <= 37; x++) {
            p.set(x, 15, 4, (x == 20 || x == 37 || x % 3 == (x < 29 ? 2 : 1)) ? BRICK : POST);
            p.set(x, 14, 2, stair(DARK, BACK, true));
        }
        trident(28, 15, 4);
        for (int z : new int[] {7, 11}) {
            for (int y = 2; y < 6; y++) {
                p.box(24, y, z, 24, y, z + 1, y == 4 ? LANTERN : ROUGH);
                p.box(33, y, z, 33, y, z + 1, y == 4 ? LANTERN : ROUGH);
            }
        }
        for (int z = 1; z < 15; z++) {
            p.box(26, 0, z, 31, 0, z, z % 4 == 2 ? ROUGH : BRICK);
            for (int x : new int[] {25, 32}) p.set(x, 0, z, z % 4 == 2 ? LANTERN : DARK);
        }
        eye();
    }

    private void trident(int x, int y, int z) {
        p.box(x, y, z, x + 1, y + 6, z, DARK);
        p.box(x - 3, y + 2, z, x + 4, y + 2, z, DARK);
        for (int k : new int[] {-3, 4}) {
            p.box(x + k, y + 2, z, x + k, y + 4, z, DARK);
            p.set(x + k, y + 5, z, LANTERN);
        }
        p.box(x, y + 7, z, x + 1, y + 7, z, LANTERN);
        p.set(x - 1, y + 1, z, stair(DARK, RIGHT, true));
        p.set(x + 2, y + 1, z, stair(DARK, LEFT, true));
    }

    /** It looks at everybody who comes through the gate, the door is right under it. */
    private void eye() {
        int[] half = {1, 2, 3, 4, 3, 2, 1};
        for (int y = 5; y <= 11; y++)
            for (int x = 25; x <= 32; x++) {
                int k = x < 29 ? 28 - x : x - 29, h = half[y - 5];
                int b = k < h ? HONEY : k == h ? DARK : BRICK;
                if (k == h - 1 && y != 8) b = ORANGE;
                if (k == 0 && y > 6 && y < 10) b = BLACK;
                p.set(x, y, 15, b);
            }
        p.box(26, 1, 15, 31, 4, 15, DARK);
        p.box(27, 1, 15, 30, 3, 15, WATER);
        for (int y = 1; y < 5; y++)
            for (int x : new int[] {25, 32}) p.set(x, y, 15, y == 3 ? LANTERN : BRICK);
        p.set(27, 4, 15, stair(DARK, LEFT, true));
        p.set(30, 4, 15, stair(DARK, RIGHT, true));
        p.box(28, 4, 15, 29, 4, 15, WATER);
    }

    private void obelisk(int x, int z) {
        p.box(x - 1, 1, z - 1, x + 1, 2, z + 1, DARK);
        p.box(x, 3, z, x, 11, z, BRICK);
        for (int s = 0; s < 4; s++) {
            int dx = s == RIGHT ? 1 : s == LEFT ? -1 : 0, dz = s == BACK ? 1 : s == FRONT ? -1 : 0;
            p.box(x + dx, 3, z + dz, x + dx, 7, z + dz, BRICK);
            p.set(x + dx, 6, z + dz, LANTERN);
            p.set(x + dx, 8, z + dz, stair(DARK, s + 2, false));
        }
        p.set(x, 11, z, LANTERN);
        p.set(x, 12, z, POST);
    }
}
