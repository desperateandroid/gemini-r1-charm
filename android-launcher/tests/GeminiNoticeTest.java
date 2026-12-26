package com.charm.launcher;

public final class GeminiNoticeTest {
    public static void main(String[] args) {
        // Direct Gemini app package always matches
        assert GeminiNotice.isGemini("com.google.android.apps.bard", null, null, null, "Reply", "Done");
        // Google app with Gemini channel group or channel id matches
        assert GeminiNotice.isGemini("com.google.android.googlequicksearchbox",
                "GeminiChannel_45", "gemini_notification_channels", "Active tasks", "Task finished", "Summary ready");
        assert GeminiNotice.isGemini("com.google.android.googlequicksearchbox",
                "convmode_notification_channel_id", null, "Live with Gemini", "Live", "Listening");
        // Google app with unrelated weather/sports channel does NOT match
        assert !GeminiNotice.isGemini("com.google.android.googlequicksearchbox",
                "weather_alerts", "weather", "Weather", "72° Sunny", "Clear skies");
        // Other apps NEVER match even if text mentions Gemini
        assert !GeminiNotice.isGemini("com.spotify.music",
                "playback", null, "Playback", "Gemini", "Now playing");
        assert !GeminiNotice.isGemini("com.android.vending",
                "updates", null, "Updates", "Gemini updated", "Installed");

        // Speech bubble text formatting
        assert GeminiNotice.bubbleText("Gemini", "Your research is ready").equals("Your research is ready");
        assert GeminiNotice.bubbleText("Live with Gemini", "Tap to return").equals("Tap to return");
        assert GeminiNotice.bubbleText("Reminder", "Call Alex at 3pm").equals("Reminder — Call Alex at 3pm");
        assert GeminiNotice.bubbleText("Summary", "Summary ready now").equals("Summary ready now");
        assert GeminiNotice.bubbleText("Only title", "").equals("Only title");
        assert GeminiNotice.bubbleText("", "Only text").equals("Only text");
        assert GeminiNotice.bubbleText("", "").isEmpty();

        System.out.println("13 Gemini notice assertions passed");
    }
}
