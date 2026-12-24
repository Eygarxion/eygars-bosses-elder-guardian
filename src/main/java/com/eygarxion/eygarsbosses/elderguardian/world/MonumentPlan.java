package com.eygarxion.eygarsbosses.elderguardian.world;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * The blocks of one monument in its own coordinates: the gate looks to z 0, the platform is y 0,
 * the room of the boss lies below it. Every monument has its own maze.
 */
public final class MonumentPlan {
    public static final byte KEEP = 0,
            WATER = 1,
            ROUGH = 2,
            BRICK = 3,
            DARK = 4,
            LANTERN = 5,
            GOLD = 6,
            SPONGE = 7,
            HONEY = 8,
            BLACK = 9,
            ORANGE = 10,
            YELLOW = 11,
            POST = 12;

    /** STAIRS + 8 * (material - ROUGH) + (upside down ? 4 : 0) + side it climbs to. */
    public static final byte STAIRS = 16;

    /** SLAB + 2 * (material - ROUGH) + (upper half ? 1 : 0). */
    public static final byte SLAB = 40, END = 46;

    public static final int FRONT = 0, RIGHT = 1, BACK = 2, LEFT = 3;
    public static final int SIZE = 58, LAST = SIZE - 1, LOW = -35, HIGH = 22;

    private static final int LAYER = SIZE * SIZE;
    private static final Map<Long, MonumentPlan> RECENT =
            Collections.synchronizedMap(
                    new LinkedHashMap<>(8, 0.75f, true) {
                        @Override
                        protected boolean removeEldestEntry(Map.Entry<Long, MonumentPlan> e) {
                            return size() > 4;
                        }
                    });

    private final byte[] cells = new byte[LAYER * (HIGH - LOW + 1)];

    MonumentPlan(long seed) {
        Random random = new Random(seed);
        new MonumentTemple(this).build();
        new MonumentMaze(this, random).build();
        new MonumentArena(this).build();
        weather(random.nextInt());
    }

    /** One monument spreads over many chunks, all of them have to see the same plan. */
    public static MonumentPlan of(long seed) {
        return RECENT.computeIfAbsent(seed, MonumentPlan::new);
    }

    private static boolean in(int x, int y, int z) {
        return x >= 0 && z >= 0 && x < SIZE && z < SIZE && y >= LOW && y <= HIGH;
    }

    public byte get(int x, int y, int z) {
        return in(x, y, z) ? cells[(y - LOW) * LAYER + z * SIZE + x] : KEEP;
    }

    void set(int x, int y, int z, int b) {
        if (in(x, y, z)) cells[(y - LOW) * LAYER + z * SIZE + x] = (byte) b;
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, int b) {
        for (int y = y0; y <= y1; y++)
            for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) set(x, y, z, b);
    }

    static int stair(int material, int side, boolean down) {
        return STAIRS + 8 * (material - ROUGH) + (down ? 4 : 0) + (side & 3);
    }

    static int slab(int material, boolean top) {
        return SLAB + 2 * (material - ROUGH) + (top ? 1 : 0);
    }

    /** The side that looks to the middle of something round. */
    static int inward(double dx, double dz) {
        if (Math.abs(dx) > Math.abs(dz)) return dx > 0 ? LEFT : RIGHT;
        return dz > 0 ? FRONT : BACK;
    }

    /** In degrees, 0 to 360. */
    static double angle(double dx, double dz) {
        return Math.toDegrees(Math.atan2(dz, dx)) + 180;
    }

    /**
     * A wall seen from outside. a runs along it to the right hand side of somebody who looks out of
     * the building, d is the distance from it; stairs are turned the same way (0 out, 1 along a).
     */
    record Wall(MonumentPlan plan, int side, int plane) {
        int x(int a, int d) {
            return side == FRONT
                    ? a
                    : side == RIGHT ? plane + d : side == BACK ? LAST - a : plane - d;
        }

        int z(int a, int d) {
            return side == FRONT
                    ? plane - d
                    : side == RIGHT ? a : side == BACK ? plane + d : LAST - a;
        }

        void put(int a, int y, int d, int b) {
            plan.set(x(a, d), y, z(a, d), b);
        }

        void stair(int a, int y, int d, int material, int to, boolean down) {
            put(a, y, d, MonumentPlan.stair(material, to + side, down));
        }
    }

    private static int hash(int x, int y, int z, int seed) {
        int n = x * 73428767 ^ y * 912931 ^ z * 42317861 ^ seed;
        n = (n ^ (n >>> 13)) * 1274126177;
        return (n ^ (n >>> 16)) & 0xffff;
    }

    /** Patches of plain prismarine in the brickwork, more of them near the ground. */
    private void weather(int seed) {
        for (int y = LOW; y <= HIGH; y++)
            for (int z = 0; z < SIZE; z++)
                for (int x = 0; x < SIZE; x++) {
                    if (get(x, y, z) != BRICK) continue;
                    int patch = hash(x / 3, (y - LOW) / 2, z / 3, seed),
                            grain = hash(x, y, z, seed);
                    int limit = y < 0 ? 17000 : y < 3 ? 21000 : 9000;
                    if (patch < limit && grain < 47000 || grain < 2200) set(x, y, z, ROUGH);
                }
    }
}
