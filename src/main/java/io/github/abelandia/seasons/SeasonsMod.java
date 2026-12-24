package io.github.abelandia.seasons;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.level.Level;

public class SeasonsMod implements ModInitializer {
    private static final int RADIUS = 64;
    private static final int COLUMNS_PER_TICK = 80;

    @Override
    public void onInitialize() {
        SelfTest.register();
        ServerTickEvents.END_SERVER_TICK.register(SeasonsMod::tick);
        // A snowball landing on a slope can set off an avalanche.
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof Snowball && Season.current == Season.WINTER) {
                Avalanche.start(entity.blockPosition());
            }
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof LightningBolt && Season.current == Season.SUMMER) {
                Summer.ignite(entity.blockPosition());
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Avalanche.clear();
            Summer.clear();
        });
    }

    private static void tick(MinecraftServer server) {
        ServerLevel level = server.getLevel(Level.OVERWORLD);
        if (level == null) return;
        Season.current = Season.fromClockTime(level.getOverworldClockTime());
        Avalanche.tick(level);
        Summer.tick(level);
        RandomSource random = level.getRandom();
        for (ServerPlayer player : level.players()) {
            Winter.player(level, player, level.getGameTime());
            BlockPos center = player.blockPosition();
            for (int i = 0; i < COLUMNS_PER_TICK; i++) {
                BlockPos column = center.offset(random.nextInt(RADIUS * 2 + 1) - RADIUS, 0,
                        random.nextInt(RADIUS * 2 + 1) - RADIUS);
                // Skip the edges so neighbor checks never reach unloaded chunks.
                if (!level.hasChunkAt(column.offset(12, 0, 12)) || !level.hasChunkAt(column.offset(-12, 0, -12))) {
                    continue;
                }
                Winter.column(level, column, random);
                switch (Season.current) {
                    case FALL -> {
                        Autumn.column(level, column, random);
                        Summer.grow(level, column, random);
                    }
                    case SUMMER -> Summer.column(level, column, random);
                    case SPRING -> Summer.grow(level, column, random);
                    default -> { }
                }
            }
        }
    }
}
