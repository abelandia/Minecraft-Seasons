package io.github.abelandia.seasons;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

/** Falling leaves that the wind piles up behind walls. */
final class Autumn {
    private Autumn() {}

    static void column(ServerLevel level, BlockPos column, RandomSource random) {
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        if (!level.getBlockState(top.below()).is(BlockTags.LEAVES) || random.nextInt(3) != 0) return;
        Direction wind = Terrain.wind(level);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, top.getX() + 0.5, top.getY(), top.getZ() + 0.5,
                3, 1.0, 0.5, 1.0, 0.02);
        // Drift downwind until something stops the leaf.
        BlockPos pos = top;
        for (int i = random.nextInt(8); i >= 0; i--) {
            BlockPos next = pos.relative(wind);
            if (!level.hasChunkAt(next)) return;
            BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, next);
            if (ground.getY() > level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos).getY() + 1) break;
            pos = next;
        }
        BlockPos landing = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
        BlockState state = level.getBlockState(landing);
        if (state.is(Blocks.LEAF_LITTER)) {
            int amount = state.getValue(BlockStateProperties.SEGMENT_AMOUNT);
            if (amount < 4) {
                level.setBlockAndUpdate(landing, state.setValue(BlockStateProperties.SEGMENT_AMOUNT, amount + 1));
            }
        } else if (state.isAir() && Blocks.LEAF_LITTER.defaultBlockState().canSurvive(level, landing)) {
            level.setBlockAndUpdate(landing, Blocks.LEAF_LITTER.defaultBlockState());
        }
    }
}
