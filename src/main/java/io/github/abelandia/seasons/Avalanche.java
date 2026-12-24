package io.github.abelandia.seasons;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Snow piled two layers above a downhill neighbor slides, and takes its neighbors with it. */
final class Avalanche {
    private static final int STEPS_PER_TICK = 40;
    private static final int MAX_QUEUE = 4000;
    private static final Deque<BlockPos> QUEUE = new ArrayDeque<>();

    private Avalanche() {}

    static void start(BlockPos pos) {
        QUEUE.add(pos);
        for (Direction side : Direction.Plane.HORIZONTAL) QUEUE.add(pos.relative(side));
    }

    static void clear() {
        QUEUE.clear();
    }

    static void tick(ServerLevel level) {
        for (int step = 0; step < STEPS_PER_TICK && !QUEUE.isEmpty(); step++) {
            BlockPos column = QUEUE.poll();
            if (level.hasChunkAt(column)) slide(level, column);
        }
    }

    private static void slide(ServerLevel level, BlockPos column) {
        BlockPos from = Terrain.surface(level, column);
        if (Terrain.layers(level.getBlockState(from)) == 0) return;
        int ground = Terrain.ground(level, from);
        BlockPos to = null;
        int lowest = Terrain.height(level, from) - 1;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = from.relative(side);
            if (!level.hasChunkAt(next)) continue;
            BlockPos surface = Terrain.surface(level, next);
            // Trees and walls raise the surface, so they stop the slide.
            if (Terrain.height(level, surface) < lowest && Terrain.ground(level, surface) < ground) {
                lowest = Terrain.height(level, surface);
                to = surface;
            }
        }
        if (to == null) return;
        int moving = Terrain.layers(level.getBlockState(from));
        for (int i = 0; i < moving; i++) {
            if (!Terrain.addSnow(level, Terrain.surface(level, to))) break;
            Terrain.removeSnow(level, from);
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, to.getX() + 0.5, to.getY() + 1.0, to.getZ() + 0.5,
                6, 0.6, 0.4, 0.6, 0.05);
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(to, 2.0)) {
                player.hurtServer(level, level.damageSources().freeze(), 2.0F);
            }
        }
        if (QUEUE.size() < MAX_QUEUE) {
            QUEUE.add(to);
            for (Direction side : Direction.Plane.HORIZONTAL) QUEUE.add(from.relative(side));
        }
    }
}
