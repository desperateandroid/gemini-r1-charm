package com.charm.vision;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * Tiny separate-package double-press Power trigger so AOSP 14 CameraGestureHelper never
 * suppresses double-press Power while Gemini Charm (com.charm.launcher) is in the foreground.
 */
public class VisionTriggerActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        Intent i = new Intent("com.charm.launcher.ACTION_VISION_TRIGGER");
        i.setPackage("com.charm.launcher");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        try {
            startActivity(i);
        } catch (Exception ignored) {}
        finish();
    }
}
