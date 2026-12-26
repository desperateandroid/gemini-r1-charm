package com.charm.launcher;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;

/**
 * Shared gravity/accelerometer auto-rotator for all Gemini Charm activities.
 * Works directly off TYPE_GRAVITY / TYPE_ACCELEROMETER because MTK's DEVICE_ORIENTATION sensor
 * does not emit events on the Rabbit R1 Android 14 GSI.
 */
final class OrientationHelper {
    interface Listener {
        void onOrientation(int orient);
    }

    private static final long HOLD_MS = 450L;
    static volatile int lastOrient = DockPolicy.ORIENT_PORTRAIT;

    private final Activity activity;
    private final SensorManager sensorManager;
    private final Listener listener;
    private boolean listening = false;
    private int pending = -1;
    private long pendingSinceMs = 0L;

    private final SensorEventListener sensorListener = new SensorEventListener() {
        @Override public void onSensorChanged(SensorEvent e) {
            if (e == null || e.values == null || e.values.length < 3 || activity.isFinishing()) return;
            int cand = DockPolicy.classifyOrientation(e.values[0], e.values[1], e.values[2], lastOrient);
            if (cand < 0 || cand == lastOrient) { pending = -1; return; }
            long now = SystemClock.uptimeMillis();
            if (cand != pending) {
                pending = cand;
                pendingSinceMs = now;
                return;
            }
            if (now - pendingSinceMs >= HOLD_MS) {
                pending = -1;
                lastOrient = cand;
                if (listener != null) {
                    listener.onOrientation(cand);
                } else {
                    applyOrientation(activity, cand);
                }
            }
        }
        @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    OrientationHelper(Activity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
        this.sensorManager = activity.getSystemService(SensorManager.class);
    }

    static int toScreenOrientation(int orient) {
        if (orient == DockPolicy.ORIENT_LANDSCAPE_LEFT) return ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
        if (orient == DockPolicy.ORIENT_LANDSCAPE_RIGHT) return ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE;
        return ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
    }

    static void applyOrientation(Activity a, int orient) {
        int req = toScreenOrientation(orient);
        if (a.getRequestedOrientation() != req) {
            a.setRequestedOrientation(req);
        }
    }

    static void applyLast(Activity a) {
        applyOrientation(a, lastOrient);
    }

    void start() {
        if (listening || sensorManager == null) return;
        Sensor s = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY);
        if (s == null) s = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (s == null) return;
        pending = -1;
        listening = sensorManager.registerListener(sensorListener, s, SensorManager.SENSOR_DELAY_UI);
    }

    void stop() {
        if (!listening || sensorManager == null) return;
        sensorManager.unregisterListener(sensorListener);
        listening = false;
        pending = -1;
    }
}
