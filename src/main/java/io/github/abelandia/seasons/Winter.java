package io.github.abelandia.seasons;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/** Snow, roofs, ice and blizzards, plus the thaw. */
final class Winter {
    private static final int WARM_LIGHT = 10;

    private Winter() {}

    static boolean cold(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).value().coldEnoughToSnow(pos, level.getSeaLevel());
    }

    static void column(ServerLevel level, BlockPos column, RandomSource random) {
        BlockPos pos = Terrain.surface(level, column);
        if (Season.current == Season.WINTER) {
            freeze(level, pos.below(), random);
            // Torches and other lights melt snow around them.
            if (level.getBrightness(LightLayer.BLOCK, pos) >= WARM_LIGHT) {
                Terrain.removeSnow(level, pos);
            } else if (level.isRaining() && cold(level, pos)) {
                snowfall(level, pos, random);
            }
        } else if (Season.current != Season.FALL && !cold(level, pos)) {
            thaw(level, pos, random);
        }
    }

    private static void snowfall(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        // Sloped roofs shed their snow onto whatever is under the low edge.
        if (below.getBlock() instanceof StairBlock) {
            Direction downhill = below.getValue(StairBlock.FACING).getOpposite();
            for (int i = 1; i <= 8; i++) {
                BlockPos landing = Terrain.surface(level, pos.relative(downhill, i));
                if (!(level.getBlockState(landing.below()).getBlock() instanceof StairBlock)
                        && landing.getY() < pos.getY()) {
                    Terrain.addSnow(level, landing);
                    return;
                }
            }
            return;
        }
        if (breakRoof(level, pos)) return;
        // Wind scours open ground and drifts snow behind walls.
        if (Terrain.sheltered(level, pos, Terrain.wind(level))) {
            Terrain.addSnow(level, pos);
            Terrain.addSnow(level, Terrain.surface(level, pos));
        } else if (random.nextBoolean()) {
            Terrain.addSnow(level, pos);
        }
    }

    /** A thin wooden roof gives way under a full block of snow. */
    private static boolean breakRoof(ServerLevel level, BlockPos pos) {
        BlockPos snow = level.getBlockState(pos).is(Blocks.SNOW) ? pos : pos.below();
        if (Terrain.layers(level.getBlockState(snow)) < 8) return false;
        BlockPos roof = snow.below();
        while (level.getBlockState(roof).is(Blocks.SNOW)) roof = roof.below();
        BlockState state = level.getBlockState(roof);
        if (!(state.is(BlockTags.PLANKS) || state.is(BlockTags.WOODEN_SLABS))) return false;
        if (!level.getBlockState(roof.below()).isAir() || !level.getBlockState(roof.below(2)).isAir()) return false;
        level.destroyBlock(roof, true);
        return true;
    }

    /** Water freezes from the shore inward, then thickens into packed ice. */
    private static void freeze(ServerLevel level, BlockPos pos, RandomSource random) {
        if (!cold(level, pos)) return;
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.WATER) && state.getFluidState().is(Fluids.WATER) && state.getFluidState().isSource()
                && level.getBlockState(pos.above()).isAir()) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState neighbor = level.getBlockState(pos.relative(side));
                if (neighbor.isSolid() || neighbor.is(Blocks.ICE) || neighbor.is(Blocks.PACKED_ICE)) {
                    level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
                    return;
                }
            }
        } else if (state.is(Blocks.ICE) && random.nextInt(12) == 0 && overWater(level, pos)) {
            level.setBlockAndUpdate(pos, Blocks.PACKED_ICE.defaultBlockState());
        }
    }

    private static boolean overWater(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(Blocks.WATER);
    }

    private static void thaw(ServerLevel level, BlockPos pos, RandomSource random) {
        // Ice over water turns back into water. Ice built on land is left alone.
        BlockState under = level.getBlockState(pos.below());
        if ((under.is(Blocks.ICE) || under.is(Blocks.PACKED_ICE)) && overWater(level, pos.below())) {
            level.setBlockAndUpdate(pos.below(), Blocks.WATER.defaultBlockState());
            return;
        }
        if (!level.getBlockState(pos).is(Blocks.SNOW)) return;
        // Shaded snow lasts longer, leaving snow in the shape of shadows.
        if (shaded(level, pos) && random.nextInt(8) != 0) return;
        boolean lastOfDrift = Terrain.layers(level.getBlockState(pos)) == 1
                && level.getBlockState(pos.below()).is(Blocks.SNOW);
        Terrain.removeSnow(level, pos);
        if (lastOfDrift && random.nextInt(4) == 0 && enclosed(level, pos.below())) {
            level.setBlockAndUpdate(pos.below(), Blocks.WATER.defaultBlockState());
        }
    }

    private static boolean enclosed(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos.below()).isSolid()) return false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState neighbor = level.getBlockState(pos.relative(side));
            if (!neighbor.isSolid() && !neighbor.is(Blocks.WATER)) return false;
        }
        return true;
    }

    /** Looks toward the sun (east in the morning, west later) for anything in the way. */
    private static boolean shaded(ServerLevel level, BlockPos pos) {
        Direction sun = Math.floorMod(level.getOverworldClockTime(), 24000L) < 6000L ? Direction.EAST : Direction.WEST;
        for (int i = 1; i <= 10; i++) {
            if (level.getBlockState(pos.relative(sun, i).above(i)).isSolid()) return true;
        }
        return false;
    }

    static void player(ServerLevel level, ServerPlayer player, long tick) {
        BlockPos feet = player.blockPosition();
        // Sprinting cracks thin ice.
        BlockPos under = feet.below();
        if (player.isSprinting() && level.getBlockState(under).is(Blocks.ICE) && overWater(level, under)
                && level.getRandom().nextInt(6) == 0) {
            level.destroyBlock(under, false);
            level.setBlockAndUpdate(under, Blocks.WATER.defaultBlockState());
        }
        // Blizzards drain hunger and health unless you are under cover or near a light.
        if (Season.current != Season.WINTER || !level.isRaining() || player.isCreative() || player.isSpectator()) return;
        BlockPos head = feet.above();
        if (!level.canSeeSky(head) || !cold(level, head)
                || level.getBrightness(LightLayer.BLOCK, head) >= WARM_LIGHT) return;
        if (tick % 40 == 0) player.causeFoodExhaustion(0.5F);
        if (tick % 160 == 0 && player.getHealth() > 6.0F) {
            player.hurtServer(level, level.damageSources().freeze(), 1.0F);
        }
    }
}
