package io.github.abelandia.seasons;

public enum Season {
    // A new world starts in summer.
    SUMMER(0.0F, 0, 0.0F),
    FALL(-0.2F, 0xC9751F, 0.7F),
    WINTER(-1.0F, 0x9C9478, 0.65F),
    SPRING(0.0F, 0x6FD14A, 0.35F);

    public static final int DAYS_PER_SEASON = 8;

    /** The season the game is in right now. Updated every tick. */
    public static volatile Season current = SUMMER;

    /** Fall colors have reached everything at or above this height. */
    public static volatile int fallLine = 200;

    /** Fall starts high up and works down over the first six days. */
    public static int fallLineFor(long clockTime) {
        long ticks = Math.floorMod(clockTime, DAYS_PER_SEASON * 24000L);
        int line = 180 - (int) (130 * Math.min(1.0, ticks / (6 * 24000.0)));
        return line / 10 * 10;
    }

    public final float temperatureOffset;
    private final int tint;
    private final float tintStrength;

    Season(float temperatureOffset, int tint, float tintStrength) {
        this.temperatureOffset = temperatureOffset;
        this.tint = tint;
        this.tintStrength = tintStrength;
    }

    public static Season fromClockTime(long clockTime) {
        long day = Math.floorDiv(clockTime, 24000L);
        return values()[(int) Math.floorMod(Math.floorDiv(day, (long) DAYS_PER_SEASON), 4L)];
    }

    /** Blends a grass or leaf color toward this season's color. */
    public int tintColor(int color) {
        if (tintStrength == 0.0F) return color;
        int result = color & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = (color >> shift) & 0xFF;
            int to = (tint >> shift) & 0xFF;
            result |= Math.round(from + (to - from) * tintStrength) << shift;
        }
        return result;
    }
}
