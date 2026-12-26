package com.charm.launcher;

import android.app.Activity;
import android.app.KeyguardManager;
import android.os.Bundle;

/**
 * Handles Android 14's native double-press Power quick-camera gesture (STILL_IMAGE_CAMERA)
 * to launch a Gemini Live camera-sharing session for real-world image analysis.
 */
public class CharmVisionActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        String action = PowerButtonPrefs.getDoublePress(this);
        if (PowerButtonPrefs.ACTION_OFF.equals(action)) {
            finish();
            return;
        }
        KeyguardManager km = getSystemService(KeyguardManager.class);
        if (km != null && km.isKeyguardLocked()) {
            km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override public void onDismissSucceeded() {
                    PowerButtonPrefs.dispatch(CharmVisionActivity.this, action);
                    finish();
                }
                @Override public void onDismissCancelled() { finish(); }
                @Override public void onDismissError() { finish(); }
            });
            return;
        }
        PowerButtonPrefs.dispatch(this, action);
        finish();
    }
}
