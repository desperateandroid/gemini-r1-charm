package com.charm.launcher;

import android.os.Handler;
import android.os.Looper;

/**
 * Automatically returns from launcher sub-screens (Controls, Apps drawer, Notifications,
 * Now Playing, Clock/Agenda) back to the main screen (Portrait Home or Landscape Dock Mode)
 * after a period of inactivity.
 */
final class IdleReturnHelper {
    static final long IDLE_MS = 2 * 60_000L; // 2 minutes

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable onIdle;
    private boolean armed = false;

    IdleReturnHelper(Runnable onIdle) {
        this.onIdle = onIdle;
    }

    void start() {
        armed = true;
        bump();
    }

    void bump() {
        if (!armed) return;
        handler.removeCallbacks(onIdle);
        handler.postDelayed(onIdle, IDLE_MS);
    }

    void stop() {
        armed = false;
        handler.removeCallbacks(onIdle);
    }
}
