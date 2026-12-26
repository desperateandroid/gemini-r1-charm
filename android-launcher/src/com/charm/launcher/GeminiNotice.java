package com.charm.launcher;

import java.util.Locale;

/** Pure-Java matching and formatting for Gemini-specific notifications (unit-tested on host). */
final class GeminiNotice {
    private GeminiNotice() {}

    static final String BARD_PKG = "com.google.android.apps.bard";
    static final String GOOGLE_PKG = "com.google.android.googlequicksearchbox";

    static boolean isGemini(String pkg, String channelId, String channelGroup, String channelName,
                            String title, String text) {
        if (BARD_PKG.equals(pkg)) return true;
        if (!GOOGLE_PKG.equals(pkg)) return false;
        return hasGeminiKeyword(channelId)
                || hasGeminiKeyword(channelGroup)
                || hasGeminiKeyword(channelName)
                || hasGeminiKeyword(title)
                || hasGeminiKeyword(text);
    }

    private static boolean hasGeminiKeyword(String s) {
        if (s == null || s.isEmpty()) return false;
        String lower = s.toLowerCase(Locale.ROOT);
        return lower.contains("gemini") || lower.contains("bard") || lower.contains("convmode");
    }

    /** Formats a Gemini notification into a concise speech-bubble line for the floating star. */
    static String bubbleText(String title, String text) {
        String ti = title == null ? "" : title.trim();
        String tx = text == null ? "" : text.trim();
        if (tx.isEmpty()) return ti;
        if (ti.isEmpty()) return tx;
        String tiLower = ti.toLowerCase(Locale.ROOT);
        if ("gemini".equals(tiLower) || "google".equals(tiLower) || "live with gemini".equals(tiLower)) {
            return tx;
        }
        if (tx.toLowerCase(Locale.ROOT).startsWith(tiLower)) return tx;
        return ti + " — " + tx;
    }
}
