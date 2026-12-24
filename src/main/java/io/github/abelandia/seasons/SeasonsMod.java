package io.github.abelandia.seasons;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public class SeasonsMod implements ModInitializer {
    private static final int RADIUS = 64;
    private static final int COLUMNS_PER_TICK = 40;
    private static final int MAX_SNOW_BLOCKS = 3;

    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(SeasonsMod::tick);
    }

    private static void tick(MinecraftServer server) {
        ServerLevel level = server.getLevel(Level.OVERWORLD);
        if (level == null) return;
        Season.current = Season.fromClockTime(level.getOverworldClockTime());
        RandomSource random = level.getRandom();
        for (ServerPlayer player : level.players()) {
            BlockPos center = player.blockPosition();
            for (int i = 0; i < COLUMNS_PER_TICK; i++) {
                BlockPos column = center.offset(random.nextInt(RADIUS * 2 + 1) - RADIUS, 0,
                        random.nextInt(RADIUS * 2 + 1) - RADIUS);
                if (level.hasChunkAt(column)) updateSnow(level, column);
            }
        }
    }

    /** Stacks snow during winter storms and melts it in spring and summer. */
    private static void updateSnow(ServerLevel level, BlockPos column) {
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        // Deep snow counts as solid ground, a single layer does not.
        BlockPos pos = level.getBlockState(top).is(Blocks.SNOW) || !level.getBlockState(top.below()).is(Blocks.SNOW)
                ? top : top.below();
        BlockState state = level.getBlockState(pos);
        boolean snow = state.is(Blocks.SNOW);
        Season season = Season.current;

        if (season == Season.WINTER) {
            if (!level.isRaining() || !level.getBiome(pos).value().coldEnoughToSnow(pos, level.getSeaLevel())) return;
            if (snow) {
                int layers = state.getValue(SnowLayerBlock.LAYERS);
                if (layers < 8) {
                    level.setBlockAndUpdate(pos, state.setValue(SnowLayerBlock.LAYERS, layers + 1));
                } else if (level.getBlockState(pos.above()).isAir()
                        && !level.getBlockState(pos.below(MAX_SNOW_BLOCKS - 1)).is(Blocks.SNOW)) {
                    level.setBlockAndUpdate(pos.above(), Blocks.SNOW.defaultBlockState());
                }
            } else if (state.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level, pos)) {
                level.setBlockAndUpdate(pos, Blocks.SNOW.defaultBlockState());
            }
        } else if (snow && season != Season.FALL
                && !level.getBiome(pos).value().coldEnoughToSnow(pos, level.getSeaLevel())) {
            int layers = state.getValue(SnowLayerBlock.LAYERS);
            level.setBlockAndUpdate(pos, layers > 1
                    ? state.setValue(SnowLayerBlock.LAYERS, layers - 1)
                    : Blocks.AIR.defaultBlockState());
        }
    }
}
