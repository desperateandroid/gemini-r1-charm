package com.charm.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;

/** Persisted user customization for Landscape Dock Mode (widgets, cycle interval, weather, keep-awake). */
final class DockPrefs {
    private DockPrefs() {}

    static final String WIDGET_CLOCK = "clock";
    static final String WIDGET_CALENDAR = "calendar";
    static final String WIDGET_WEATHER = "weather";
    static final String WIDGET_MEDIA = "media";

    static final String AWAKE_CHARGING = "charging";
    static final String AWAKE_ALWAYS = "always";
    static final String AWAKE_TIMEOUT = "timeout";

    static final String NIGHT_AUTO = "auto";
    static final String NIGHT_ON = "on";
    static final String NIGHT_OFF = "off";

    private static final String PREFS = "charm_dock_prefs";
    private static final String KEY_CLOCK = "w_clock";
    private static final String KEY_CALENDAR = "w_calendar";
    private static final String KEY_WEATHER = "w_weather";
    private static final String KEY_MEDIA = "w_media";
    private static final String KEY_CYCLE_MIN = "cycle_min";
    private static final String KEY_AWAKE = "awake_mode";
    private static final String KEY_NIGHT = "nightstand_mode";
    private static final String KEY_FLIP_SLEEP = "flip_to_sleep";
    private static final String KEY_FAHRENHEIT = "temp_fahrenheit";
    private static final String KEY_CITY = "weather_city";
    private static final String KEY_LAT = "weather_lat";
    private static final String KEY_LON = "weather_lon";
    private static final String KEY_CACHED_TEMP = "w_temp";
    private static final String KEY_CACHED_HIGH = "w_high";
    private static final String KEY_CACHED_LOW = "w_low";
    private static final String KEY_CACHED_CODE = "w_code";
    private static final String KEY_CACHED_AT = "w_at";
    private static final String KEY_CACHED_FAHR = "w_fahr";

    private static final int[] CYCLE_OPTIONS = {2, 5, 10, 1, 0};
    private static final String[] AWAKE_OPTIONS = {AWAKE_CHARGING, AWAKE_ALWAYS, AWAKE_TIMEOUT};
    private static final String[] NIGHT_OPTIONS = {NIGHT_AUTO, NIGHT_ON, NIGHT_OFF};

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static boolean isWidgetEnabled(Context c, String widget) {
        SharedPreferences p = prefs(c);
        switch (widget) {
            case WIDGET_CLOCK: return p.getBoolean(KEY_CLOCK, true);
            case WIDGET_CALENDAR: return p.getBoolean(KEY_CALENDAR, true);
            case WIDGET_WEATHER: return p.getBoolean(KEY_WEATHER, true);
            case WIDGET_MEDIA: return p.getBoolean(KEY_MEDIA, true);
            default: return false;
        }
    }

    /** Toggles a widget, ensuring at least one always-available widget remains enabled. */
    static boolean toggleWidget(Context c, String widget) {
        boolean cur = isWidgetEnabled(c, widget);
        if (cur && !WIDGET_MEDIA.equals(widget) && enabledWidgets(c, false).size() <= 1) return true;
        String key = WIDGET_CLOCK.equals(widget) ? KEY_CLOCK
                : WIDGET_CALENDAR.equals(widget) ? KEY_CALENDAR
                : WIDGET_WEATHER.equals(widget) ? KEY_WEATHER : KEY_MEDIA;
        prefs(c).edit().putBoolean(key, !cur).apply();
        return !cur;
    }

    static List<String> enabledWidgets(Context c) {
        return enabledWidgets(c, false);
    }

    static List<String> enabledWidgets(Context c, boolean hasActiveMedia) {
        List<String> out = new ArrayList<>();
        if (isWidgetEnabled(c, WIDGET_CLOCK)) out.add(WIDGET_CLOCK);
        if (hasActiveMedia && isWidgetEnabled(c, WIDGET_MEDIA)) out.add(WIDGET_MEDIA);
        if (isWidgetEnabled(c, WIDGET_CALENDAR)) out.add(WIDGET_CALENDAR);
        if (isWidgetEnabled(c, WIDGET_WEATHER)) out.add(WIDGET_WEATHER);
        if (out.isEmpty()) out.add(WIDGET_CLOCK);
        return out;
    }

    static String nightstandMode(Context c) {
        return prefs(c).getString(KEY_NIGHT, NIGHT_AUTO);
    }

    static String nextNightstandMode(Context c) {
        String cur = nightstandMode(c);
        String next = NIGHT_OPTIONS[0];
        for (int i = 0; i < NIGHT_OPTIONS.length; i++) {
            if (NIGHT_OPTIONS[i].equals(cur)) {
                next = NIGHT_OPTIONS[(i + 1) % NIGHT_OPTIONS.length];
                break;
            }
        }
        prefs(c).edit().putString(KEY_NIGHT, next).apply();
        return next;
    }

    static String nightstandLabel(String mode) {
        if (NIGHT_ON.equals(mode)) return "Always dim";
        if (NIGHT_OFF.equals(mode)) return "Off";
        return "Auto (10p–7a)";
    }

    static boolean isNightstandActiveNow(Context c) {
        String mode = nightstandMode(c);
        if (NIGHT_ON.equals(mode)) return true;
        if (NIGHT_OFF.equals(mode)) return false;
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        return DockPolicy.isNightHour(hour, DockPolicy.NIGHT_START_HOUR, DockPolicy.NIGHT_END_HOUR);
    }

    static boolean flipToSleepEnabled(Context c) {
        return prefs(c).getBoolean(KEY_FLIP_SLEEP, true);
    }

    static boolean toggleFlipToSleep(Context c) {
        boolean next = !flipToSleepEnabled(c);
        prefs(c).edit().putBoolean(KEY_FLIP_SLEEP, next).apply();
        return next;
    }

    static int cycleMinutes(Context c) {
        return prefs(c).getInt(KEY_CYCLE_MIN, 2);
    }

    static int nextCycleMinutes(Context c) {
        int cur = cycleMinutes(c);
        int next = CYCLE_OPTIONS[0];
        for (int i = 0; i < CYCLE_OPTIONS.length; i++) {
            if (CYCLE_OPTIONS[i] == cur) {
                next = CYCLE_OPTIONS[(i + 1) % CYCLE_OPTIONS.length];
                break;
            }
        }
        prefs(c).edit().putInt(KEY_CYCLE_MIN, next).apply();
        return next;
    }

    static String cycleLabel(int minutes) {
        return minutes <= 0 ? "Off" : minutes + " min";
    }

    static String awakeMode(Context c) {
        return prefs(c).getString(KEY_AWAKE, AWAKE_CHARGING);
    }

    static String nextAwakeMode(Context c) {
        String cur = awakeMode(c);
        String next = AWAKE_OPTIONS[0];
        for (int i = 0; i < AWAKE_OPTIONS.length; i++) {
            if (AWAKE_OPTIONS[i].equals(cur)) {
                next = AWAKE_OPTIONS[(i + 1) % AWAKE_OPTIONS.length];
                break;
            }
        }
        prefs(c).edit().putString(KEY_AWAKE, next).apply();
        return next;
    }

    static String awakeLabel(String mode) {
        if (AWAKE_ALWAYS.equals(mode)) return "Always on";
        if (AWAKE_TIMEOUT.equals(mode)) return "Normal timeout";
        return "While charging";
    }

    static boolean useFahrenheit(Context c) {
        return prefs(c).getBoolean(KEY_FAHRENHEIT, true);
    }

    static boolean toggleFahrenheit(Context c) {
        boolean next = !useFahrenheit(c);
        prefs(c).edit().putBoolean(KEY_FAHRENHEIT, next).putLong(KEY_CACHED_AT, 0L).apply();
        return next;
    }

    static String weatherCity(Context c) {
        return prefs(c).getString(KEY_CITY, "");
    }

    static boolean hasLocation(Context c) {
        SharedPreferences p = prefs(c);
        return p.contains(KEY_LAT) && p.contains(KEY_LON);
    }

    static double weatherLat(Context c) {
        return Double.longBitsToDouble(prefs(c).getLong(KEY_LAT, Double.doubleToRawLongBits(0.0)));
    }

    static double weatherLon(Context c) {
        return Double.longBitsToDouble(prefs(c).getLong(KEY_LON, Double.doubleToRawLongBits(0.0)));
    }

    static void saveLocation(Context c, String city, double lat, double lon) {
        prefs(c).edit()
                .putString(KEY_CITY, city == null ? "" : city.trim())
                .putLong(KEY_LAT, Double.doubleToRawLongBits(lat))
                .putLong(KEY_LON, Double.doubleToRawLongBits(lon))
                .putLong(KEY_CACHED_AT, 0L)
                .apply();
    }

    static final class WeatherSnapshot {
        final String city, condition;
        final int temp, high, low, code;
        final boolean fahrenheit;
        final long fetchedAt;

        WeatherSnapshot(String city, int temp, int high, int low, int code, boolean fahrenheit, long fetchedAt) {
            this.city = city;
            this.temp = temp;
            this.high = high;
            this.low = low;
            this.code = code;
            this.condition = DockPolicy.weatherLabel(code);
            this.fahrenheit = fahrenheit;
            this.fetchedAt = fetchedAt;
        }
    }

    static void saveWeather(Context c, int temp, int high, int low, int code, boolean fahrenheit) {
        prefs(c).edit()
                .putInt(KEY_CACHED_TEMP, temp)
                .putInt(KEY_CACHED_HIGH, high)
                .putInt(KEY_CACHED_LOW, low)
                .putInt(KEY_CACHED_CODE, code)
                .putBoolean(KEY_CACHED_FAHR, fahrenheit)
                .putLong(KEY_CACHED_AT, System.currentTimeMillis())
                .apply();
    }

    static WeatherSnapshot cachedWeather(Context c) {
        SharedPreferences p = prefs(c);
        long at = p.getLong(KEY_CACHED_AT, 0L);
        if (at <= 0L) return null;
        if (p.getBoolean(KEY_CACHED_FAHR, true) != useFahrenheit(c)) return null;
        return new WeatherSnapshot(
                p.getString(KEY_CITY, ""),
                p.getInt(KEY_CACHED_TEMP, 0),
                p.getInt(KEY_CACHED_HIGH, 0),
                p.getInt(KEY_CACHED_LOW, 0),
                p.getInt(KEY_CACHED_CODE, 0),
                p.getBoolean(KEY_CACHED_FAHR, true),
                at);
    }
}
