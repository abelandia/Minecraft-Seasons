package io.github.abelandia.seasons;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class SeasonsClient implements ClientModInitializer {
    private Season shown;
    private int shownLine;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null) {
                shown = null;
                return;
            }
            Season.current = Season.fromClockTime(client.level.getOverworldClockTime());
            Season.fallLine = Season.fallLineFor(client.level.getOverworldClockTime());
            // Redraw the world when the season changes so the colors update.
            if (Season.current != shown || (Season.current == Season.FALL && Season.fallLine != shownLine)) {
                shownLine = Season.fallLine;
                shown = Season.current;
                client.level.clearTintCaches();
                client.levelExtractor.allChanged();
            }
        });
    }
}
