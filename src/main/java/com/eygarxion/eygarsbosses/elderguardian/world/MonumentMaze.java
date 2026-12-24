package com.eygarxion.eygarsbosses.elderguardian.world;

import static com.eygarxion.eygarsbosses.elderguardian.world.MonumentPlan.*;
import static com.eygarxion.eygarsbosses.elderguardian.world.MonumentTemple.LINE;
import static com.eygarxion.eygarsbosses.elderguardian.world.MonumentTemple.STOREY;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The rooms of the temple. The way from the gate to the well above the boss and up to the gold
 * under the dome leads through a maze that is different in every monument.
 */
final class MonumentMaze {
    private static final int UP = 4, DOWN = 5;
    private static final int[] DC = {0, 1, 0, -1, 0, 0},
            DR = {-1, 0, 1, 0, 0, 0},
            DL = {0, 0, 0, 0, 1, -1};
    private static final int HALL = id(2, 1, 0), GALLERY = id(2, 1, 1), WELL = id(2, 2, 0);
    private static final int ROOMS = 50;

    private final MonumentPlan p;
    private final Random random;

    /** Per room the open sides as bits, and those that are open over the whole width. */
    private final int[] open = new int[ROOMS], wide = new int[ROOMS];

    /** Which quarter of the room the hole in its ceiling is in. */
    private final int[] hatch = new int[ROOMS];

    MonumentMaze(MonumentPlan p, Random random) {
        this.p = p;
        this.random = random;
    }

    private static int id(int c, int r, int l) {
        return l * 25 + r * 5 + c;
    }

    private static boolean room(int id) {
        return MonumentTemple.room(id % 5, id / 5 % 5, id / 25);
    }

    private static int next(int id, int side) {
        int c = id % 5 + DC[side], r = id / 5 % 5 + DR[side], l = id / 25 + DL[side];
        // the wall opposite the gate has no doors
        if (c == 2 && id % 5 == 2 && r + id / 5 % 5 == 3) return -1;
        return MonumentTemple.room(c, r, l) ? id(c, r, l) : -1;
    }

    private static int back(int side) {
        return side < 4 ? (side + 2) % 4 : side == UP ? DOWN : UP;
    }

    private void join(int id, int side) {
        open[id] |= 1 << side;
        open[next(id, side)] |= 1 << back(side);
    }

    private boolean isOpen(int id, int side) {
        return (open[id] >> side & 1) != 0;
    }

    void build() {
        dig();
        int[] far = distances();
        int side = RIGHT, stairs = id(3, 2, 1);
        for (int s : new int[] {BACK, LEFT})
            if (far[next(WELL, s)] > far[next(WELL, side)]) side = s;
        join(WELL, side);
        for (int id : new int[] {id(1, 2, 1), id(2, 3, 1)}) if (far[id] > far[stairs]) stairs = id;
        for (int id = 0; id < 25; id++) hatch[id] = random.nextInt(4);
        List<Integer> sponge = spongeRooms(far);
        for (int id = 0; id < ROOMS; id++) {
            if (!room(id) || id == HALL || id == GALLERY || id == WELL) continue;
            floor(id);
            if (sponge.contains(id)) sponges(id);
            else furnish(id);
        }
        hall();
        treasury(stairs);
        for (int id = 0; id < ROOMS; id++) if (room(id)) connect(id);
        well();
    }

    /** Walks at random and turns back at dead ends, so there is exactly one way to every room. */
    private void dig() {
        boolean[] seen = new boolean[ROOMS];
        seen[WELL] = seen[HALL] = seen[GALLERY] = true;
        join(HALL, UP);
        ArrayDeque<Integer> path = new ArrayDeque<>(List.of(GALLERY, HALL));
        List<Integer> sides = new ArrayList<>(List.of(FRONT, RIGHT, BACK, LEFT, UP, DOWN));
        while (!path.isEmpty()) {
            int id = path.peek(), way = -1;
            Collections.shuffle(sides, random);
            for (int s : sides) {
                int n = next(id, s);
                if (n < 0 || seen[n]) continue;
                way = s;
                if (s < 4 || random.nextInt(3) == 0) break;
            }
            if (way < 0) {
                path.pop();
                continue;
            }
            join(id, way);
            if (random.nextInt(7) == 0) wide[id] |= 1 << way;
            seen[next(id, way)] = true;
            path.push(next(id, way));
        }
        // a few more doors, otherwise every wrong turn means going all the way back
        for (int id = 0; id < ROOMS; id++)
            for (int s : new int[] {RIGHT, BACK, UP}) {
                if (!room(id) || id == WELL) continue;
                int n = next(id, s);
                if (n >= 0 && n != WELL && random.nextInt(s == UP ? 14 : 8) == 0) join(id, s);
            }
    }

    private int[] distances() {
        int[] far = new int[ROOMS];
        Arrays.fill(far, -1);
        far[HALL] = 0;
        ArrayDeque<Integer> todo = new ArrayDeque<>(List.of(HALL));
        while (!todo.isEmpty()) {
            int id = todo.poll();
            for (int s = 0; s < 6; s++) {
                if (!isOpen(id, s) || far[next(id, s)] >= 0) continue;
                far[next(id, s)] = far[id] + 1;
                todo.add(next(id, s));
            }
        }
        return far;
    }

    /** Two dead ends far away from the gate. */
    private List<Integer> spongeRooms(int[] far) {
        List<Integer> out = new ArrayList<>();
        for (int id = 0; id < ROOMS; id++)
            if (room(id) && id != WELL && id != HALL && id != GALLERY) out.add(id);
        out.sort((a, b) -> Integer.compare(score(b, far), score(a, far)));
        return out.subList(0, 2);
    }

    private int score(int id, int[] far) {
        return far[id] - 40 * Integer.bitCount(open[id]);
    }

    private void put(int id, int i, int j, int k, int b) {
        p.set(LINE[id % 5] + 1 + i, id / 25 * STOREY + 1 + j, LINE[id / 5 % 5] + 1 + k, b);
    }

    private void fill(int id, int i0, int j0, int k0, int i1, int j1, int k1, int b) {
        for (int j = j0; j <= j1; j++)
            for (int k = k0; k <= k1; k++) for (int i = i0; i <= i1; i++) put(id, i, j, k, b);
    }

    private void floor(int id) {
        int look = random.nextInt(4);
        for (int k = 0; k < 8; k++)
            for (int i = 0; i < 8; i++) {
                int e = Math.min(Math.min(i, k), Math.min(7 - i, 7 - k));
                boolean mark =
                        look == 0
                                ? e == 1
                                : look == 1
                                        ? (i / 2 + k / 2) % 2 == 0
                                        : look == 2 ? i == k || i == 7 - k : e == 3;
                put(id, i, -1, k, mark ? look == 1 ? ROUGH : DARK : BRICK);
            }
    }

    private void sponges(int id) {
        for (int k = 0; k < 8; k++)
            for (int i = 0; i < 8; i++) {
                if (random.nextInt(3) == 0) continue;
                put(id, i, 3, k, SPONGE);
                if (random.nextInt(4) == 0) put(id, i, 2, k, SPONGE);
            }
        for (int i : new int[] {0, 7}) for (int k : new int[] {0, 7}) put(id, i, 0, k, LANTERN);
    }

    private void furnish(int id) {
        switch (random.nextInt(6)) {
            case 0 -> { // four pillars
                for (int i : new int[] {1, 6})
                    for (int k : new int[] {1, 6}) {
                        fill(id, i, 0, k, i, 3, k, BRICK);
                        put(id, i, 1, k, LANTERN);
                    }
            }
            case 1 -> { // walls that stand in the way, all turned the same way round
                for (int n = 0; n < 3; n++) {
                    fill(id, 2, 0, n, 2, 2, n, BRICK);
                    fill(id, 5, 0, 7 - n, 5, 2, 7 - n, BRICK);
                    fill(id, 7 - n, 0, 2, 7 - n, 2, 2, BRICK);
                    fill(id, n, 0, 5, n, 2, 5, BRICK);
                }
                for (int[] a : new int[][] {{2, 2}, {5, 5}, {5, 2}, {2, 5}})
                    put(id, a[0], 2, a[1], DARK);
                fill(id, 3, 4, 3, 4, 4, 4, LANTERN);
            }
            case 2 -> { // beams
                for (int n = 0; n < 8; n++)
                    for (int m : new int[] {2, 5}) {
                        put(id, n, 3, m, DARK);
                        put(id, m, 3, n, DARK);
                    }
                for (int i : new int[] {2, 5})
                    for (int k : new int[] {2, 5}) put(id, i, 3, k, LANTERN);
            }
            case 3 -> { // corners filled up, a round room
                for (int i : new int[] {0, 7})
                    for (int k : new int[] {0, 7}) {
                        int a = i == 0 ? 1 : 6, b = k == 0 ? 1 : 6;
                        fill(id, i, 0, k, i, 3, k, BRICK);
                        fill(id, a, 0, k, a, 3, k, BRICK);
                        fill(id, i, 0, b, i, 3, b, BRICK);
                        put(id, a, 1, b, LANTERN);
                        put(id, a, 0, b, DARK);
                        put(id, a, 2, b, slab(DARK, false));
                    }
            }
            case 4 -> { // a grating across the room
                int m = random.nextBoolean() ? 2 : 5;
                boolean across = random.nextBoolean();
                for (int n = 0; n < 8; n++)
                    for (int j = 0; j < 4; j++) {
                        int b = j == 3 || n % 7 == 0 ? DARK : POST;
                        if (across) put(id, n, j, m, b);
                        else put(id, m, j, n, b);
                    }
                fill(id, 3, 4, 3, 4, 4, 4, LANTERN);
            }
            default -> { // nearly empty and dark
                for (int i : new int[] {0, 7})
                    for (int k : new int[] {0, 7}) fill(id, i, 0, k, i, 3, k, DARK);
                put(id, random.nextBoolean() ? 0 : 7, 1, 0, LANTERN);
            }
        }
    }

    private void hall() {
        fill(HALL, 0, 4, 0, 7, 4, 7, WATER);
        for (int i : new int[] {0, 7})
            for (int k : new int[] {0, 7}) {
                fill(HALL, i, 0, k, i, 8, k, DARK);
                put(HALL, i, 3, k, LANTERN);
                put(HALL, i, 7, k, LANTERN);
            }
        for (int k = 0; k < 8; k++)
            for (int i = 0; i < 8; i++)
                put(
                        HALL,
                        i,
                        -1,
                        k,
                        (i + k) % 2 == 0 ? DARK : i > 1 && i < 6 && k > 1 && k < 6 ? BRICK : ROUGH);
        // the sign of the guardian on the wall behind it
        fill(HALL, 3, 0, 8, 4, 7, 8, DARK);
        fill(HALL, 1, 4, 8, 6, 4, 8, DARK);
        for (int i : new int[] {1, 6}) {
            fill(HALL, i, 4, 8, i, 5, 8, DARK);
            put(HALL, i, 6, 8, LANTERN);
        }
        fill(HALL, 3, 8, 8, 4, 8, 8, LANTERN);
    }

    /** The hall under the dome, eight blocks of gold walled in at its middle. */
    private void treasury(int from) {
        int y = 2 * STOREY;
        for (int z = 16; z <= LAST - 16; z++)
            for (int x = 16; x <= LAST - 16; x++) {
                double dx = x - 28.5, dz = z - 28.5, r = Math.hypot(dx, dz);
                if (r > 12) continue;
                boolean ring = r > 11 || Math.abs(r - 6.5) < 0.6;
                p.set(x, y, z, ring ? DARK : (int) (angle(dx, dz) / 22.5) % 2 == 0 ? BRICK : ROUGH);
                if (r < 4.6)
                    p.set(x, y + 1, z, r > 3.7 ? stair(DARK, inward(dx, dz), false) : DARK);
            }
        p.box(27, y + 2, 27, 30, y + 5, 30, DARK);
        p.box(28, y + 3, 28, 29, y + 4, 29, GOLD);
        for (int x : new int[] {27, 30})
            for (int z : new int[] {27, 30}) p.box(x, y + 3, z, x, y + 4, z, LANTERN);
        for (int x : new int[] {28, 29})
            for (int z : new int[] {28, 29}) p.set(x, y + 6, z, slab(DARK, false));
        for (int s : new int[] {-1, 1})
            for (int t : new int[] {-1, 1})
                for (int[] c : new int[][] {{8, 3}, {3, 8}}) {
                    int x = (int) (28.5 + s * (c[0] + 0.5)), z = (int) (28.5 + t * (c[1] + 0.5));
                    p.box(x, y + 1, z, x, y + 8, z, BRICK);
                    p.set(x, y + 1, z, DARK);
                    p.set(x, y + 4, z, LANTERN);
                }
        int c = from % 5,
                r = from / 5 % 5,
                i = c == 1 ? 4 : c == 3 ? 1 : 2 + random.nextInt(3),
                k = r == 3 ? 1 : 2 + random.nextInt(3);
        fill(from, i - 1, 4, k - 1, i + 3, 4, k + 3, DARK);
        fill(from, i, 0, k, i + 2, 5, k + 2, WATER);
    }

    private void well() {
        for (int k = 0; k < 8; k++)
            for (int i = 0; i < 8; i++) {
                boolean rim = i == 0 || k == 0 || i == 7 || k == 7;
                put(WELL, i, -1, k, rim ? (i + k) % 7 == 0 ? LANTERN : DARK : WATER);
            }
        for (int i : new int[] {0, 7})
            for (int k : new int[] {0, 7})
                fill(WELL, i, 0, k, i, 3, k, i == k || i + k == 7 ? DARK : BRICK);
    }

    private void connect(int id) {
        for (int s : new int[] {RIGHT, BACK}) {
            int n = next(id, s);
            if (n < 0) continue;
            if (isOpen(id, s))
                door(id, s, (wide[id] >> s & 1) != 0 || (wide[n] >> back(s) & 1) != 0);
            else if (random.nextInt(5) < 2
                    && id != HALL
                    && n != HALL
                    && id != GALLERY
                    && n != GALLERY) blind(id, s);
        }
        if (id == HALL || !isOpen(id, UP)) return;
        int q = hatch[id], i = (q & 1) == 0 ? 1 : 4, k = (q & 2) == 0 ? 1 : 4;
        fill(id, i - 1, 4, k - 1, i + 3, 4, k + 3, DARK);
        fill(id, i, 0, k, i + 2, 7, k + 2, WATER);
    }

    /** n runs along the wall, m goes through it. */
    private void wall(int id, int side, int n, int j, int m, int b) {
        if (side == RIGHT) put(id, 8 + m, j, n, b);
        else put(id, n, j, 8 + m, b);
    }

    private void door(int id, int side, boolean wide) {
        int a = wide ? 1 : 3, b = wide ? 6 : 4, less = side == RIGHT ? FRONT : LEFT;
        for (int n = a - 1; n <= b + 1; n++)
            for (int j = 0; j < 4; j++)
                wall(id, side, n, j, 0, n < a || n > b || j == 3 ? DARK : WATER);
        wall(id, side, a, 2, 0, stair(DARK, less, true));
        wall(id, side, b, 2, 0, stair(DARK, less + 2, true));
        for (int j = 0; j < 3; j++)
            for (int n = 3; n < 5; n++)
                for (int m = 1; m < 5; m++) {
                    wall(id, side, n, j, -m, WATER);
                    wall(id, side, n, j, m, WATER);
                }
    }

    /** Looks like a door and is none. */
    private void blind(int id, int side) {
        for (int n = 2; n < 6; n++)
            for (int j = 0; j < 4; j++)
                wall(id, side, n, j, 0, n == 2 || n == 5 || j == 3 ? DARK : ROUGH);
    }
}
