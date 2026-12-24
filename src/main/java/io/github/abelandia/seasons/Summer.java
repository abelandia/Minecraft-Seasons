package io.github.abelandia.seasons;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Drying ponds and wildfires. The fire is simulated with particles and only removes
 * plants, natural trees and grass, so it cannot spread into buildings.
 */
final class Summer {
    private static final int MAX_BURN = 1500;
    private static final Deque<BlockPos> FIRE = new ArrayDeque<>();
    private static final Set<Long> SEEN = new HashSet<>();

    private Summer() {}

    static void ignite(BlockPos pos) {
        if (FIRE.isEmpty()) SEEN.clear();
        spreadTo(pos);
    }

    static void clear() {
        FIRE.clear();
        SEEN.clear();
    }

    private static void spreadTo(BlockPos column) {
        if (SEEN.size() < MAX_BURN && SEEN.add(BlockPos.asLong(column.getX(), 0, column.getZ()))) FIRE.add(column);
    }

    static void tick(ServerLevel level) {
        RandomSource random = level.getRandom();
        if (level.getGameTime() % 4 != 0) return;
        for (int i = Math.min(FIRE.size(), 25); i > 0; i--) {
            BlockPos column = FIRE.poll();
            if (!level.hasChunkAt(column) || !burn(level, column, random)) continue;
            Direction wind = Terrain.wind(level);
            spreadTo(column.relative(wind));
            if (random.nextInt(3) != 0) spreadTo(column.relative(wind, 2));
            if (random.nextBoolean()) spreadTo(column.relative(wind.getClockWise()));
            if (random.nextBoolean()) spreadTo(column.relative(wind.getCounterClockWise()));
        }
    }

    /** Burns one column. Returns false when there is nothing to carry the fire onward. */
    private static boolean burn(ServerLevel level, BlockPos column, RandomSource random) {
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        boolean tree = false;
        BlockPos pos = top.below();
        while (natural(level.getBlockState(pos)) || (tree && level.getBlockState(pos).is(BlockTags.LOGS))) {
            tree = true;
            level.removeBlock(pos, false);
            pos = pos.below();
        }
        while (level.getBlockState(pos).isAir() && tree) pos = pos.below();
        BlockState ground = level.getBlockState(pos);
        if (!ground.is(Blocks.GRASS_BLOCK)) return tree;
        BlockPos above = pos.above();
        if (!level.getBlockState(above).getFluidState().isEmpty()) return false;
        if (level.getBlockState(above).canBeReplaced() || level.getBlockState(above).is(Blocks.LEAF_LITTER)) {
            level.removeBlock(above, false);
        }
        level.setBlockAndUpdate(pos, Blocks.COARSE_DIRT.defaultBlockState());
        level.sendParticles(ParticleTypes.FLAME, above.getX() + 0.5, above.getY() + 0.3, above.getZ() + 0.5,
                12, 0.4, 0.3, 0.4, 0.02);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, above.getX() + 0.5, above.getY() + 1.0, above.getZ() + 0.5,
                3, 0.3, 0.5, 0.3, 0.01);
        // Burned ground grows back as forest.
        if (random.nextInt(14) == 0 && level.getBlockState(above).isAir()) {
            level.setBlockAndUpdate(above, Blocks.OAK_SAPLING.defaultBlockState());
        }
        return true;
    }

    private static boolean natural(BlockState state) {
        return state.is(BlockTags.LEAVES) && !state.getValue(LeavesBlock.PERSISTENT);
    }

    static void column(ServerLevel level, BlockPos column, RandomSource random) {
        if (level.isRaining()) return;
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        BlockPos water = top.below();
        if (random.nextInt(4) != 0 || !level.getBlockState(water).is(Blocks.WATER)) return;
        if (level.getBlockState(water.below()).is(Blocks.WATER)) return;
        // Only small, shallow ponds dry up, and never water that feeds a farm.
        Deque<BlockPos> open = new ArrayDeque<>();
        Set<BlockPos> pond = new HashSet<>();
        open.add(water);
        pond.add(water);
        while (!open.isEmpty()) {
            BlockPos next = open.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos neighbor = next.relative(side);
                if (level.getBlockState(neighbor).is(Blocks.WATER) && pond.add(neighbor)) open.add(neighbor);
            }
            if (pond.size() > 12) return;
        }
        for (BlockPos near : BlockPos.betweenClosed(water.offset(-4, 0, -4), water.offset(4, 1, 4))) {
            if (level.getBlockState(near).is(Blocks.FARMLAND)) return;
        }
        level.removeBlock(water, false);
    }

    /** Saplings grow quickly in spring and fall. */
    static void grow(ServerLevel level, BlockPos column, RandomSource random) {
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SaplingBlock sapling) sapling.advanceTree(level, pos, state, random);
    }
}
