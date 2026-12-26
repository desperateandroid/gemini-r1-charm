package com.charm.launcher;

import android.app.Activity;
import android.app.KeyguardManager;
import android.os.Bundle;

/** Fallback ACTION_ASSIST activity for long-press Power -> Gemini Live. */
public class CharmAssistActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        dispatchAndFinish(PowerButtonPrefs.getLongPress(this));
    }

    private void dispatchAndFinish(String action) {
        KeyguardManager km = getSystemService(KeyguardManager.class);
        if (km != null && km.isKeyguardLocked()) {
            km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override public void onDismissSucceeded() {
                    PowerButtonPrefs.dispatch(CharmAssistActivity.this, action);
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
