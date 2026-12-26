package com.charm.launcher;

/** Pure-Java orientation hysteresis, carousel indexing, and WMO weather labels for Dock Mode. */
final class DockPolicy {
    private DockPolicy() {}

    static final int ORIENT_PORTRAIT = 0;
    static final int ORIENT_LANDSCAPE_LEFT = 1;   // resting on left edge (ROTATION_90)
    static final int ORIENT_LANDSCAPE_RIGHT = 2;  // resting on right edge (ROTATION_270)

    /**
     * Evaluates accelerometer/gravity (ax, ay, az) in m/s^2 for Rabbit R1 portrait vs cassette-case
     * landscape (allowing an upward recline up to ~58 degrees so the cassette stand stays locked).
     * Returns -1 when flat or ambiguous (keep current orientation).
     */
    static int classifyOrientation(float ax, float ay, float az, int current) {
        // Ignore when lying nearly flat on a table.
        if (Math.abs(az) > 8.4f) return -1;
        float absX = Math.abs(ax);
        float absY = Math.abs(ay);
        float enterThresh = 5.4f;
        float ratio = 1.30f;

        if (ax > enterThresh && ax > absY * ratio) return ORIENT_LANDSCAPE_LEFT;
        if (ax < -enterThresh && -ax > absY * ratio) return ORIENT_LANDSCAPE_RIGHT;
        if (ay > enterThresh && ay > absX * ratio) return ORIENT_PORTRAIT;
        return -1;
    }

    static boolean isLandscape(int orient) {
        return orient == ORIENT_LANDSCAPE_LEFT || orient == ORIENT_LANDSCAPE_RIGHT;
    }

    static int stepWidget(int current, int dir, int count) {
        if (count <= 1) return 0;
        return Math.floorMod(current + dir, count);
    }

    static String weatherLabel(int wmoCode) {
        if (wmoCode == 0) return "Clear";
        if (wmoCode == 1) return "Mostly clear";
        if (wmoCode == 2) return "Partly cloudy";
        if (wmoCode == 3) return "Overcast";
        if (wmoCode == 45 || wmoCode == 48) return "Foggy";
        if (wmoCode >= 51 && wmoCode <= 57) return "Drizzle";
        if (wmoCode >= 61 && wmoCode <= 67) return "Rain";
        if (wmoCode >= 71 && wmoCode <= 77) return "Snow";
        if (wmoCode >= 80 && wmoCode <= 82) return "Showers";
        if (wmoCode == 85 || wmoCode == 86) return "Snow showers";
        if (wmoCode >= 95 && wmoCode <= 99) return "Thunderstorm";
        return "Weather";
    }
}
