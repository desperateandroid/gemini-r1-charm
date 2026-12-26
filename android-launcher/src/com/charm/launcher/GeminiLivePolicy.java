package com.charm.launcher;

import java.util.Locale;

/** Pure-Java matching for Gemini Live voice and camera-sharing UI controls (unit-tested on host). */
final class GeminiLivePolicy {
    private GeminiLivePolicy() {}

    static boolean isLiveEntryButton(String contentDesc) {
        if (contentDesc == null) return false;
        String d = contentDesc.trim().toLowerCase(Locale.ROOT);
        return d.equals("open gemini live") || d.equals("go live") || d.equals("start gemini live");
    }

    /** True when the Gemini Live session toolbar is already visible on screen. */
    static boolean isLiveSessionControl(String contentDesc) {
        if (contentDesc == null) return false;
        String d = contentDesc.trim().toLowerCase(Locale.ROOT);
        return d.equals("end live mode") || d.equals("end live session") || d.equals("toggle camera");
    }

    /** True when Gemini Live's live video/camera share button is ready to turn ON. */
    static boolean isCameraShareButton(String contentDesc, String text, String viewId) {
        String d = norm(contentDesc);
        String t = norm(text);
        String id = norm(viewId);

        if (isExcluded(d) || isExcluded(t) || isExcluded(id)) return false;

        if (matchesTurnOnPhrase(d) || matchesTurnOnPhrase(t)) return true;
        if (d.equals("camera") || d.equals("video") || t.equals("camera") || t.equals("video")) {
            return true;
        }
        return (id.contains("video_button") || id.contains("camera_button")
                || id.contains("live_video") || id.contains("live_camera")
                || id.contains("share_camera"))
                && !d.contains("off") && !t.contains("off");
    }

    /** True when Gemini Live camera sharing is already active (so we don't toggle it off). */
    static boolean isCameraActiveButton(String contentDesc, String text, String stateDesc,
                                        boolean checked, boolean selected) {
        String d = norm(contentDesc);
        String t = norm(text);
        String st = norm(stateDesc);
        if (isActivePhrase(d) || isActivePhrase(t)) return true;
        if (d.equals("toggle camera") || t.equals("toggle camera")) {
            return checked || selected || st.equals("on") || st.equals("checked") || st.equals("active");
        }
        return false;
    }

    private static boolean matchesTurnOnPhrase(String s) {
        return s.equals("toggle camera")
                || s.contains("turn on camera")
                || s.contains("share camera")
                || s.contains("start camera")
                || s.contains("turn on video")
                || s.contains("share video")
                || s.contains("start video")
                || s.contains("switch to video")
                || s.contains("enable camera")
                || s.contains("video call");
    }

    private static boolean isActivePhrase(String s) {
        return s.contains("turn off camera")
                || s.contains("stop sharing camera")
                || s.contains("stop camera")
                || s.contains("turn off video")
                || s.contains("stop video")
                || s.contains("stop sharing video");
    }

    private static boolean isExcluded(String s) {
        if (s.isEmpty()) return false;
        return s.contains("turn off")
                || s.contains("stop")
                || s.contains("disable")
                || s.contains("switch camera")
                || s.contains("switch to front")
                || s.contains("switch to rear")
                || s.contains("switch to back")
                || s.contains("flip")
                || s.contains("selfie")
                || s.contains("rear")
                || s.contains("front")
                || s.contains("rotate")
                || s.contains("gallery")
                || s.contains("photo")
                || s.contains("attach")
                || s.contains("upload")
                || s.contains("screen")
                || s.contains("permission")
                || s.contains("settings");
    }

    private static String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }
}
