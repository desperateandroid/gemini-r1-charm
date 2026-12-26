package com.charm.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.util.Log;

/**
 * In-launcher configuration for Power / Side button gestures:
 * - Short press: native hardware Sleep / Wake
 * - Long press:  Gemini Live (default), Gemini Live Camera, or Android Power Menu
 * - Double press: Gemini Live Camera (default), Gemini Live, Aperture Camera, or Off
 */
final class PowerButtonPrefs {
    private PowerButtonPrefs() {}

    private static final String TAG = "CharmButton";
    private static final String PREFS = "charm_button_prefs";
    private static final String KEY_LONG = "long_press_action";
    private static final String KEY_DOUBLE = "double_press_action";
    private static final String KEY_HOME_ON_SLEEP = "home_on_sleep";

    static final String ACTION_LIVE = "live";
    static final String ACTION_VISION = "vision";
    static final String ACTION_CAMERA = "camera";
    static final String ACTION_POWER_MENU = "power_menu";
    static final String ACTION_OFF = "off";

    private static final String[] LONG_CYCLE = {ACTION_LIVE, ACTION_VISION, ACTION_POWER_MENU};
    private static final String[] DOUBLE_CYCLE = {ACTION_VISION, ACTION_LIVE, ACTION_CAMERA, ACTION_OFF};

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static String getLongPress(Context c) {
        return prefs(c).getString(KEY_LONG, ACTION_LIVE);
    }

    static String getDoublePress(Context c) {
        return prefs(c).getString(KEY_DOUBLE, ACTION_VISION);
    }

    static boolean homeOnSleep(Context c) {
        return prefs(c).getBoolean(KEY_HOME_ON_SLEEP, true);
    }

    static boolean toggleHomeOnSleep(Context c) {
        boolean next = !homeOnSleep(c);
        prefs(c).edit().putBoolean(KEY_HOME_ON_SLEEP, next).apply();
        return next;
    }

    static String cycleLongPress(Context c) {
        String next = nextIn(LONG_CYCLE, getLongPress(c));
        prefs(c).edit().putString(KEY_LONG, next).apply();
        applySystemGestures(c);
        return next;
    }

    static String cycleDoublePress(Context c) {
        String next = nextIn(DOUBLE_CYCLE, getDoublePress(c));
        prefs(c).edit().putString(KEY_DOUBLE, next).apply();
        applySystemGestures(c);
        return next;
    }

    static String label(String action) {
        switch (action == null ? "" : action) {
            case ACTION_LIVE: return "Gemini Live";
            case ACTION_VISION: return "Live Camera";
            case ACTION_CAMERA: return "Aperture";
            case ACTION_POWER_MENU: return "Power menu";
            case ACTION_OFF: return "Off";
            default: return "Gemini Live";
        }
    }

    static String shortSummary(Context c) {
        return shortWord(getLongPress(c)) + " · " + shortWord(getDoublePress(c));
    }

    private static String shortWord(String action) {
        switch (action == null ? "" : action) {
            case ACTION_LIVE: return "Live";
            case ACTION_VISION: return "Vision";
            case ACTION_CAMERA: return "Cam";
            case ACTION_POWER_MENU: return "Menu";
            case ACTION_OFF: return "Off";
            default: return "Live";
        }
    }

    /** Applies matching Android 14 system power-button settings when WRITE_SECURE_SETTINGS is granted. */
    static boolean applySystemGestures(Context c) {
        if (c.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        try {
            // AOSP PhoneWindowManager: 5 = LONG_PRESS_POWER_ASSISTANT, 1 = LONG_PRESS_POWER_GLOBAL_ACTIONS
            int longVal = ACTION_POWER_MENU.equals(getLongPress(c)) ? 1 : 5;
            Settings.Global.putInt(c.getContentResolver(), "power_button_long_press", longVal);
            if (longVal == 5) {
                Settings.Secure.putString(c.getContentResolver(), "assistant",
                        c.getPackageName() + "/.CharmAssistActivity");
            }

            // AOSP GestureLauncherService: 0 = double-press power enabled, 1 = disabled
            int doubleDisabled = ACTION_OFF.equals(getDoublePress(c)) ? 1 : 0;
            Settings.Secure.putInt(c.getContentResolver(),
                    "camera_double_tap_power_gesture_disabled", doubleDisabled);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "could not write power button settings", e);
            return false;
        }
    }

    static boolean isCharmAssistant(Context c) {
        try {
            String cur = Settings.Secure.getString(c.getContentResolver(), "assistant");
            return cur != null && cur.startsWith(c.getPackageName() + "/");
        } catch (Exception e) {
            return false;
        }
    }

    static void dispatch(Context c, String action) {
        Context app = c.getApplicationContext();
        switch (action == null ? ACTION_LIVE : action) {
            case ACTION_VISION:
                Haptics.play(app, "ptt_start");
                if (!LockService.openGeminiLiveCamera()) launchPackage(app, MainActivity.GEMINI);
                break;
            case ACTION_LIVE:
                Haptics.play(app, "ptt_start");
                if (!LockService.openGeminiLive()) launchPackage(app, MainActivity.GEMINI);
                break;
            case ACTION_CAMERA:
                Haptics.play(app, "tick");
                LockService.markCameraLaunching();
                launchPackage(app, MainActivity.CAMERA);
                break;
            default:
                break;
        }
    }

    private static void launchPackage(Context c, String pkg) {
        Intent i = c.getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { c.startActivity(i); } catch (Exception ignored) {}
        }
    }

    private static String nextIn(String[] items, String cur) {
        for (int i = 0; i < items.length; i++) {
            if (items[i].equals(cur)) return items[(i + 1) % items.length];
        }
        return items[0];
    }
}
