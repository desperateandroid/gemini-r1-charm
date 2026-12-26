package com.charm.launcher;

/** Pure-Java orientation hysteresis, flip-to-sleep, nightstand schedule, and weather moods. */
final class DockPolicy {
    private DockPolicy() {}

    static final int ORIENT_PORTRAIT = 0;
    static final int ORIENT_LANDSCAPE_LEFT = 1;   // resting on left edge (ROTATION_90)
    static final int ORIENT_LANDSCAPE_RIGHT = 2;  // resting on right edge (ROTATION_270)

    static final int NIGHT_START_HOUR = 22; // 10:00 PM
    static final int NIGHT_END_HOUR = 7;    //  7:00 AM

    /**
     * Evaluates accelerometer/gravity (ax, ay, az) in m/s^2 for Rabbit R1 portrait vs cassette-case
     * landscape (allowing an upward recline up to ~58 degrees so the cassette stand stays locked).
     * Returns -1 when flat or ambiguous (keep current orientation).
     */
    static int classifyOrientation(float ax, float ay, float az, int current) {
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

    /** True when the R1 is placed flat face-down on a surface (gravity along -Z). */
    static boolean isFaceDown(float ax, float ay, float az) {
        return az < -8.2f && Math.abs(ax) < 3.0f && Math.abs(ay) < 3.0f;
    }

    /** True when hour (0..23) falls inside the [startHour, endHour) nightstand window (supports midnight wrap). */
    static boolean isNightHour(int hour, int startHour, int endHour) {
        if (hour < 0 || hour > 23) return false;
        if (startHour == endHour) return false;
        if (startHour < endHour) return hour >= startHour && hour < endHour;
        return hour >= startHour || hour < endHour;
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

    static final int WEATHER_SUNNY = 0;
    static final int WEATHER_CLOUDY = 1;
    static final int WEATHER_RAIN = 2;
    static final int WEATHER_SNOW = 3;
    static final int WEATHER_STORM = 4;

    /** Maps WMO weather code to an atmospheric OrbView style bucket. */
    static int weatherStyle(int wmoCode) {
        if (wmoCode == 0 || wmoCode == 1) return WEATHER_SUNNY;
        if (wmoCode == 2 || wmoCode == 3 || wmoCode == 45 || wmoCode == 48) return WEATHER_CLOUDY;
        if ((wmoCode >= 71 && wmoCode <= 77) || wmoCode == 85 || wmoCode == 86) return WEATHER_SNOW;
        if (wmoCode >= 95 && wmoCode <= 99) return WEATHER_STORM;
        if ((wmoCode >= 51 && wmoCode <= 67) || (wmoCode >= 80 && wmoCode <= 82)) return WEATHER_RAIN;
        return WEATHER_CLOUDY;
    }

    /** Ambient glow tint RGB for the floating Gemini orb based on WMO weather code. */
    static int weatherMoodColor(int wmoCode) {
        if (wmoCode == 0 || wmoCode == 1) return 0xFFFFC14D; // warm solar gold
        if (wmoCode == 2 || wmoCode == 3 || wmoCode == 45 || wmoCode == 48) return 0xFFA8C7FA; // soft cloud sky
        if ((wmoCode >= 71 && wmoCode <= 77) || wmoCode == 85 || wmoCode == 86) return 0xFFC2E7FF; // crisp icy cyan
        if (wmoCode >= 95 && wmoCode <= 99) return 0xFF9B7BFF; // electric storm violet
        if ((wmoCode >= 51 && wmoCode <= 67) || (wmoCode >= 80 && wmoCode <= 82)) return 0xFF38BDF8; // rain blue
        return 0xFF4285F4;
    }
}
