package com.charm.launcher;

public final class GeminiLivePolicyTest {
    public static void main(String[] args) {
        // Live entry button
        assert GeminiLivePolicy.isLiveEntryButton("Open Gemini Live");
        assert GeminiLivePolicy.isLiveEntryButton("Go Live");
        assert !GeminiLivePolicy.isLiveEntryButton("Send message");
        assert !GeminiLivePolicy.isLiveEntryButton(null);

        // Live toolbar presence
        assert GeminiLivePolicy.isLiveSessionControl("End Live mode");
        assert GeminiLivePolicy.isLiveSessionControl("Toggle camera");
        assert !GeminiLivePolicy.isLiveSessionControl("Ask Gemini");

        // Positive camera sharing buttons in Gemini Live (including new "Toggle camera" UI)
        assert GeminiLivePolicy.isCameraShareButton("Toggle camera", null, null);
        assert GeminiLivePolicy.isCameraShareButton("Turn on camera", null, null);
        assert GeminiLivePolicy.isCameraShareButton("Share camera", null, null);
        assert GeminiLivePolicy.isCameraShareButton("Turn on video", null, null);
        assert GeminiLivePolicy.isCameraShareButton("Switch to video", null, null);
        assert GeminiLivePolicy.isCameraShareButton("Camera", null, null);
        assert GeminiLivePolicy.isCameraShareButton("Video", null, null);
        assert GeminiLivePolicy.isCameraShareButton(null, "Share camera", null);
        assert GeminiLivePolicy.isCameraShareButton(null, null, "com.google.android.googlequicksearchbox:id/live_video_button");

        // Negative cases: must NOT press off/stop/flip/gallery/screen-share buttons
        assert !GeminiLivePolicy.isCameraShareButton("Turn off camera", null, null);
        assert !GeminiLivePolicy.isCameraShareButton("Stop sharing camera", null, null);
        assert !GeminiLivePolicy.isCameraShareButton("Switch to rear camera", null, null);
        assert !GeminiLivePolicy.isCameraShareButton("Switch to front camera", null, null);
        assert !GeminiLivePolicy.isCameraShareButton("Flip camera", null, null);
        assert !GeminiLivePolicy.isCameraShareButton("Share screen", null, null);
        assert !GeminiLivePolicy.isCameraShareButton("Attach photo", null, null);
        assert !GeminiLivePolicy.isCameraShareButton("Camera settings", null, null);
        assert !GeminiLivePolicy.isCameraShareButton("End Live mode", null, null);

        // Active camera detection
        assert GeminiLivePolicy.isCameraActiveButton("Turn off camera", null, null, false, false);
        assert GeminiLivePolicy.isCameraActiveButton("Stop sharing camera", null, null, false, false);
        assert GeminiLivePolicy.isCameraActiveButton(null, "Turn off video", null, false, false);
        assert GeminiLivePolicy.isCameraActiveButton("Toggle camera", null, null, true, false);
        assert GeminiLivePolicy.isCameraActiveButton("Toggle camera", null, "On", false, false);
        assert !GeminiLivePolicy.isCameraActiveButton("Toggle camera", null, "Off", false, false);
        assert !GeminiLivePolicy.isCameraActiveButton("Turn on camera", null, null, false, false);

        System.out.println("31 Gemini Live policy assertions passed");
    }
}
