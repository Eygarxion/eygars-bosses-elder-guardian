package com.eygarxion.eygarsbosses.elderguardian.world;

import static com.eygarxion.eygarsbosses.elderguardian.world.MonumentPlan.*;

import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianAccess;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/** Builds the part of a monument that lies in one chunk and fits the sea floor to it. */
public final class MonumentBuilder {
    private static final Block[] STONE = {
        Blocks.PRISMARINE,
        Blocks.PRISMARINE_BRICKS,
        Blocks.DARK_PRISMARINE,
        Blocks.SEA_LANTERN,
        Blocks.GOLD_BLOCK,
        Blocks.WET_SPONGE,
        Blocks.HONEYCOMB_BLOCK,
        Blocks.BLACK_CONCRETE,
        Blocks.ORANGE_TERRACOTTA,
        Blocks.YELLOW_CONCRETE
    };
    private static final Block[] STAIR = {
        Blocks.PRISMARINE_STAIRS, Blocks.PRISMARINE_BRICK_STAIRS, Blocks.DARK_PRISMARINE_STAIRS
    };
    private static final Block[] HALF = {
        Blocks.PRISMARINE_SLAB, Blocks.PRISMARINE_BRICK_SLAB, Blocks.DARK_PRISMARINE_SLAB
    };

    private final WorldGenLevel level;
    private final Monument m;
    private final BoundingBox chunk;
    private final Heightmap.Types floor;
    private final BlockState[] states = new BlockState[END];
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    public MonumentBuilder(WorldGenLevel level, Monument m, BoundingBox chunk) {
        this.level = level;
        this.m = m;
        this.chunk = chunk;
        // the command /place works on finished chunks, those have no worldgen heightmap
        floor =
                level instanceof WorldGenRegion
                        ? Heightmap.Types.OCEAN_FLOOR_WG
                        : Heightmap.Types.OCEAN_FLOOR;
        for (int b = WATER; b < END; b++) states[b] = state(b);
    }

    private BlockState state(int b) {
        if (b == WATER) return Blocks.WATER.defaultBlockState();
        if (b < POST) return STONE[b - ROUGH].defaultBlockState();
        if (b >= SLAB)
            return HALF[(b - SLAB) / 2]
                    .defaultBlockState()
                    .setValue(SlabBlock.TYPE, (b - SLAB) % 2 == 1 ? SlabType.TOP : SlabType.BOTTOM)
                    .setValue(SlabBlock.WATERLOGGED, true);
        if (b >= STAIRS) {
            int k = (b - STAIRS) % 8;
            return STAIR[(b - STAIRS) / 8]
                    .defaultBlockState()
                    .setValue(StairBlock.FACING, m.side(k % 4))
                    .setValue(StairBlock.HALF, k > 3 ? Half.TOP : Half.BOTTOM)
                    .setValue(StairBlock.WATERLOGGED, true);
        }
        return Blocks.PRISMARINE_WALL.defaultBlockState().setValue(WallBlock.WATERLOGGED, true);
    }

    public void build() {
        int x0 = Math.max(chunk.minX(), m.minX() - Monument.MARGIN),
                x1 = Math.min(chunk.maxX(), m.minX() + LAST + Monument.MARGIN),
                z0 = Math.max(chunk.minZ(), m.minZ() - Monument.MARGIN),
                z1 = Math.min(chunk.maxZ(), m.minZ() + LAST + Monument.MARGIN);
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                int lx = m.localX(x, z), lz = m.localZ(x, z);
                int out = Math.max(Math.max(-lx, lx - LAST), Math.max(-lz, lz - LAST));
                seaFloor(x, z, lx, lz, out);
                if (out > 0) continue;
                for (int y = LOW; y <= HIGH; y++) {
                    int b = m.plan().get(lx, y, lz);
                    if (b != KEEP) set(x, m.minY() + y, z, b);
                }
                if (lx == 28 && lz == 28) boss(x, z);
            }
    }

    private void set(int x, int y, int z, int b) {
        level.setBlock(pos.set(x, y, z), states[b], 2);
        // stairs and walls look at their neighbours, some of those are in chunks still to come
        if (b >= POST && b < SLAB && level instanceof WorldGenRegion)
            level.getChunk(pos).markPosForPostprocessing(pos);
    }

    /** Sand and rubble lean against the walls, and hills end before they reach the platform. */
    private void seaFloor(int x, int z, int lx, int lz, int out) {
        int top = level.getHeight(floor, x, z) - 1, base = m.minY();
        BlockState ground = level.getBlockState(pos.set(x, top, z));
        boolean natural =
                ground.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) && !ground.is(BlockTags.ICE);
        double swell = Math.sin(x * 0.37 + z * 0.11) + Math.cos(z * 0.29 - x * 0.07);
        if (natural && out > 0) {
            // even ground in front of the gate
            double beside = Math.max(0, Math.abs(lx - 28.5) - 9), k = out;
            if (lz < 0) k = Math.max(0, out - Math.max(0, 4 - 0.35 * beside));
            int slope = base + (int) (0.9 * k + 0.07 * k * k + 0.6 * swell - 1.2);
            if (top > slope) {
                top = dig(x, z, top, slope);
                level.setBlock(pos.set(x, top, z), ground, 2);
            }
        } else if (natural && top > base + HIGH) dig(x, z, top, base + HIGH);

        double wall = MonumentArena.octagon(lx - 28.5, lz - 28.5) - MonumentArena.OUTER;
        if (wall <= 0) {
            // only where the sea is deeper than the room of the boss
            for (int y = base + LOW - 1; wall > -3 && y > top; y--) set(x, y, z, BRICK);
            return;
        }
        if (lz < 0 && lx >= 24 && lx <= 33) {
            steps(x, z, lx, base + lz, top);
            return;
        }
        int a = Math.min(lx, LAST - lx), b = Math.min(lz, LAST - lz);
        if (a > 0 && b > 0 && a < 6 && b < 6) {
            boolean corner = (a == 1 || a == 5) && (b == 1 || b == 5);
            for (int y = top + 1; y < base - 1; y++) set(x, y, z, corner ? DARK : BRICK);
            return;
        }
        int pile =
                Math.min(top + (int) (5.5 - 0.8 * wall + swell), base - 2 - Math.max(0, out) / 3);
        for (int y = top + 1; natural && y <= pile; y++) {
            if (y == pile && (x * 31 + z * 17 & 7) == 0) set(x, y, z, ROUGH);
            else level.setBlock(pos.set(x, y, z), ground, 2);
        }
    }

    /** Down to the given height, returns the first solid block below. */
    private int dig(int x, int z, int top, int to) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (; top > to; top--)
            level.setBlock(pos.set(x, top, z), top < level.getSeaLevel() ? states[WATER] : air, 2);
        while (top > m.minY() + LOW && !level.getBlockState(pos.set(x, top, z)).blocksMotion())
            top--;
        return top;
    }

    /** From the gate down to the ground. */
    private void steps(int x, int z, int lx, int y, int top) {
        if (y <= top) return;
        for (int i = top + 1; i < y; i++) set(x, i, z, BRICK);
        boolean side = lx == 24 || lx == 33;
        set(x, y, z, side ? DARK : stair(BRICK, BACK, false));
        if (side) set(x, y + 1, z, POST);
    }

    private void boss(int x, int z) {
        ElderGuardian g = EntityType.ELDER_GUARDIAN.create(level.getLevel());
        if (g == null) return;
        BlockPos at = new BlockPos(x, m.minY() + MonumentArena.PAVING + 12, z);
        g.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        ((GuardianAccess) g)
                .eygarsGuardian$brain()
                .setArena(
                        new Vec3(at.getX() + 0.5, at.getY(), at.getZ() + 0.5),
                        MonumentArena.RADIUS,
                        m.minY() + MonumentArena.PAVING + 2,
                        m.minY() + MonumentArena.TOP + 1);
        g.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
        level.addFreshEntityWithPassengers(g);
    }
}
