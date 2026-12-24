package io.github.abelandia.seasons;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

final class SelfTest {
    private static int ticks;
    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks != 40) return;
            var level = server.getLevel(Level.OVERWORLD);
            var random = level.getRandom();
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) level.getChunk(x, z);
            for (Season season : Season.values()) {
                Season.current = season;
                for (int x = -40; x <= 40; x++) for (int z = -40; z <= 40; z++) {
                    BlockPos c = new BlockPos(x, 64, z);
                    Winter.column(level, c, random);
                    Autumn.column(level, c, random);
                    Summer.column(level, c, random);
                    Summer.grow(level, c, random);
                }
                System.out.println("SELFTEST season ok " + season);
            }
            // A snow staircase must slide downhill.
            for (int i = 0; i < 5; i++) {
                for (int z = -1; z <= 1; z++) for (int y = 200; y <= 205 - i; y++) {
                    level.setBlockAndUpdate(new BlockPos(i, y, z), Blocks.STONE.defaultBlockState());
                }
                for (int n = 0; n < 6; n++) Terrain.addSnow(level, Terrain.surface(level, new BlockPos(i, 200, 0)));
            }
            Avalanche.start(new BlockPos(0, 206, 0));
            for (int i = 0; i < 500; i++) Avalanche.tick(level);
            System.out.println("SELFTEST top layers after slide " + Terrain.layers(level.getBlockState(Terrain.surface(level, new BlockPos(0, 200, 0)))));
            for (int x = -20; x <= 20; x += 5) for (int z = -20; z <= 20; z += 5) Summer.ignite(new BlockPos(x, 64, z));
            System.out.println("SELFTEST done");
        });
    }
}
