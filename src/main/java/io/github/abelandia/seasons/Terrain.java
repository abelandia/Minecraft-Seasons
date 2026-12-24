package io.github.abelandia.seasons;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Shared helpers for reading and changing the ground. */
final class Terrain {
    static final int MAX_SNOW_BLOCKS = 3;

    private Terrain() {}

    /** The topmost snow block in a column, or the open space above the ground. */
    static BlockPos surface(ServerLevel level, BlockPos column) {
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        // Deep snow counts as solid ground, a single layer does not.
        return level.getBlockState(top).is(Blocks.SNOW) || !level.getBlockState(top.below()).is(Blocks.SNOW)
                ? top : top.below();
    }

    static int layers(BlockState state) {
        return state.is(Blocks.SNOW) ? state.getValue(SnowLayerBlock.LAYERS) : 0;
    }

    /** Surface height counted in snow layers, eight to a block. */
    static int height(ServerLevel level, BlockPos surface) {
        return surface.getY() * 8 + layers(level.getBlockState(surface));
    }

    /** Height of the ground under any snow. */
    static int ground(ServerLevel level, BlockPos surface) {
        BlockPos pos = surface;
        while (level.getBlockState(pos.below()).is(Blocks.SNOW)) pos = pos.below();
        return pos.getY();
    }

    static boolean addSnow(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.SNOW)) {
            int layers = layers(state);
            if (layers < 8) {
                return level.setBlockAndUpdate(pos, state.setValue(SnowLayerBlock.LAYERS, layers + 1));
            }
            if (level.getBlockState(pos.below(MAX_SNOW_BLOCKS - 1)).is(Blocks.SNOW)) return false;
            pos = pos.above();
            state = level.getBlockState(pos);
        }
        return state.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level, pos)
                && level.setBlockAndUpdate(pos, Blocks.SNOW.defaultBlockState());
    }

    static void removeSnow(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        int layers = layers(state);
        if (layers == 0) return;
        level.setBlockAndUpdate(pos, layers > 1
                ? state.setValue(SnowLayerBlock.LAYERS, layers - 1)
                : Blocks.AIR.defaultBlockState());
    }

    /** The wind blows one way for a whole day. */
    static Direction wind(ServerLevel level) {
        long day = Math.floorDiv(level.getOverworldClockTime(), 24000L);
        return Direction.from2DDataValue((int) Math.floorMod(day * 31 + day / 3, 4L));
    }

    /** True if something tall stands just upwind, so drifting things settle here. */
    static boolean sheltered(ServerLevel level, BlockPos pos, Direction wind) {
        for (int i = 1; i <= 4; i++) {
            if (level.getBlockState(pos.relative(wind.getOpposite(), i)).isSolid()
                    && !level.getBlockState(pos.relative(wind.getOpposite(), i)).is(Blocks.SNOW)) return true;
        }
        return false;
    }
}
