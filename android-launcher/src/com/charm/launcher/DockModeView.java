package com.charm.launcher;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Landscape Dock Mode for the Rabbit R1 cassette-case stand (640x480):
 * Vertical 50/50 split down the center:
 * - Left half: customizable auto-cycling vertical widget carousel (Clock + Alarm, Calendar, Weather)
 *   with a persistent top-left mini digital clock whenever Calendar or Weather is shown.
 * - Right half: full floating Gemini Charm dancing & tilt-reactive, clickable for Gemini Live.
 */
final class DockModeView extends LinearLayout {
    interface Listener {
        void onInvokeGeminiLive();
        void onOpenClock();
        void onOpenCalendar();
        void onOpenDockSettings();
        void onRefreshWeather();
        void onOpenGeminiNotice();
        void onDismissGeminiNotice();
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Listener listener;
    private final float scale;

    private final FrameLayout leftPane;
    private final LinearLayout miniClockBar;
    private final LinearLayout dotRail;
    private final View clockCard, calendarCard, weatherCard;
    private final TextView clockAlarmText;
    private final LinearLayout calendarList;
    private final TextView weatherTemp, weatherCond, weatherHiLo, weatherCity, weatherRefreshBtn;

    private final OrbView dockOrb;
    private final LinearLayout dockBubble;
    private final TextView dockBubbleText;
    private final BatteryGlyph batteryGlyph;
    private final TextView batteryText;

    private List<String> enabledWidgets = new ArrayList<>();
    private int currentIdx = 0;
    private boolean active = false;
    private boolean charging = false;
    private float swipeStartX, swipeStartY;
    private boolean swipeConsumed;

    private final Runnable autoCycle = new Runnable() {
        @Override public void run() {
            if (!active) return;
            if (enabledWidgets.size() > 1) {
                stepWidget(1, false);
            }
            scheduleAutoCycle();
        }
    };

    DockModeView(Context c, Listener listener) {
        super(c);
        this.listener = listener;
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        float longSide = Math.max(dm.widthPixels, dm.heightPixels);
        float shortSide = Math.min(dm.widthPixels, dm.heightPixels);
        this.scale = Math.max(0.5f, Math.min(longSide / 640f, shortSide / 480f));

        setOrientation(HORIZONTAL);
        setBackgroundColor(Ui.BG);
        setClipChildren(false);
        setClipToPadding(false);

        // ---- Left Half (50%): Vertical Widget Carousel + Top-Left Mini Clock ----
        leftPane = new FrameLayout(c) {
            @Override
            public boolean onInterceptTouchEvent(MotionEvent e) {
                return handleCarouselIntercept(e) || super.onInterceptTouchEvent(e);
            }

            @Override
            public boolean onTouchEvent(MotionEvent e) {
                return handleCarouselTouch(e) || super.onTouchEvent(e);
            }
        };
        leftPane.setClickable(true);
        Ui.noFocus(leftPane);

        // Persistent top-left mini digital clock (shown on Calendar & Weather widgets)
        miniClockBar = new LinearLayout(c);
        miniClockBar.setOrientation(HORIZONTAL);
        miniClockBar.setGravity(Gravity.CENTER_VERTICAL);
        miniClockBar.setPadding(dpx(26), dpx(18), dpx(16), 0);

        TextClock miniTime = new TextClock(c);
        miniTime.setFormat12Hour("h:mm");
        miniTime.setFormat24Hour("H:mm");
        miniTime.setTextSize(TypedValue.COMPLEX_UNIT_PX, dpx(28f));
        miniTime.setTypeface(Ui.MEDIUM);
        miniTime.setFontFeatureSettings("tnum");
        miniTime.setIncludeFontPadding(false);
        miniTime.setTextColor(Ui.TEXT);
        miniClockBar.addView(miniTime);

        TextClock miniDate = new TextClock(c);
        miniDate.setFormat12Hour("EEE, MMM d");
        miniDate.setFormat24Hour("EEE, MMM d");
        miniDate.setTextSize(TypedValue.COMPLEX_UNIT_PX, dpx(15f));
        miniDate.setTypeface(Ui.REGULAR);
        miniDate.setTextColor(Ui.TEXT_SUB);
        miniDate.setPadding(dpx(10), dpx(2), 0, 0);
        miniClockBar.addView(miniDate);

        // Build the 3 widget cards
        LinearLayout clockBox = new LinearLayout(c);
        clockBox.setOrientation(VERTICAL);
        clockBox.setGravity(Gravity.CENTER);
        clockBox.setPadding(dpx(26), dpx(18), dpx(18), dpx(18));

        TextClock bigClock = new TextClock(c);
        bigClock.setFormat12Hour("h:mm");
        bigClock.setFormat24Hour("H:mm");
        bigClock.setTextSize(TypedValue.COMPLEX_UNIT_PX, dpx(94f));
        bigClock.setTypeface(Ui.REGULAR);
        bigClock.setLetterSpacing(-0.04f);
        bigClock.setFontFeatureSettings("tnum");
        bigClock.setIncludeFontPadding(false);
        bigClock.setTextColor(Ui.TEXT);
        bigClock.setGravity(Gravity.CENTER);
        clockBox.addView(bigClock);

        TextClock bigDate = new TextClock(c);
        bigDate.setFormat12Hour("EEEE, MMM d");
        bigDate.setFormat24Hour("EEEE, MMM d");
        bigDate.setTextSize(TypedValue.COMPLEX_UNIT_PX, dpx(18f));
        bigDate.setTypeface(Ui.MEDIUM);
        bigDate.setTextColor(Ui.TEXT_SUB);
        bigDate.setGravity(Gravity.CENTER);
        LayoutParams bdLp = new LayoutParams(-2, -2);
        bdLp.topMargin = dpx(4);
        clockBox.addView(bigDate, bdLp);

        LinearLayout alarmPill = new LinearLayout(c);
        alarmPill.setOrientation(HORIZONTAL);
        alarmPill.setGravity(Gravity.CENTER_VERTICAL);
        alarmPill.setBackground(Ui.rounded(Ui.TILE, dpx(20f)));
        alarmPill.setPadding(dpx(16), dpx(9), dpx(18), dpx(9));
        alarmPill.addView(Ui.icon(c, R.drawable.ic_alarm, Ui.AMBER_TONAL, dpx(18)));
        clockAlarmText = Ui.text(c, "No alarm", dpx(16f), Ui.MEDIUM, Ui.TEXT_SUB);
        clockAlarmText.setPadding(dpx(8), 0, 0, 0);
        clockAlarmText.setSingleLine(true);
        clockAlarmText.setEllipsize(TextUtils.TruncateAt.END);
        alarmPill.addView(clockAlarmText);
        alarmPill.setOnClickListener(v -> { Haptics.play(getContext(), "tick"); listener.onOpenClock(); });
        Ui.noFocus(alarmPill);
        Ui.springTouch(alarmPill);
        LayoutParams apLp = new LayoutParams(-2, -2);
        apLp.topMargin = dpx(22);
        clockBox.addView(alarmPill, apLp);
        clockCard = clockBox;

        // Calendar Card
        LinearLayout calBox = new LinearLayout(c);
        calBox.setOrientation(VERTICAL);
        calBox.setGravity(Gravity.CENTER_VERTICAL);
        calBox.setPadding(dpx(26), dpx(66), dpx(18), dpx(22));

        LinearLayout calHdr = new LinearLayout(c);
        calHdr.setOrientation(HORIZONTAL);
        calHdr.setGravity(Gravity.CENTER_VERTICAL);
        calHdr.addView(Ui.icon(c, R.drawable.ic_calendar, Ui.PRIMARY, dpx(18)));
        TextView calTitle = Ui.text(c, "Calendar", dpx(17f), Ui.MEDIUM, Ui.PRIMARY);
        calTitle.setPadding(dpx(8), 0, 0, 0);
        calHdr.addView(calTitle);
        LayoutParams chLp = new LayoutParams(-2, -2);
        chLp.bottomMargin = dpx(12);
        calBox.addView(calHdr, chLp);

        calendarList = new LinearLayout(c);
        calendarList.setOrientation(VERTICAL);
        calBox.addView(calendarList, new LayoutParams(-1, -2));
        calBox.setOnClickListener(v -> { Haptics.play(getContext(), "tick"); listener.onOpenCalendar(); });
        Ui.noFocus(calBox);
        calendarCard = calBox;

        // Weather Card
        LinearLayout wBox = new LinearLayout(c);
        wBox.setOrientation(VERTICAL);
        wBox.setGravity(Gravity.CENTER_VERTICAL);
        wBox.setPadding(dpx(26), dpx(64), dpx(18), dpx(22));

        LinearLayout wHdr = new LinearLayout(c);
        wHdr.setOrientation(HORIZONTAL);
        wHdr.setGravity(Gravity.CENTER_VERTICAL);
        wHdr.addView(Ui.icon(c, R.drawable.ic_sun, Ui.AMBER_TONAL, dpx(18)));
        TextView wHdrTxt = Ui.text(c, "Weather", dpx(17f), Ui.MEDIUM, Ui.AMBER_TONAL);
        wHdrTxt.setPadding(dpx(8), 0, 0, 0);
        wHdr.addView(wHdrTxt, new LayoutParams(0, -2, 1f));
        wHdrTxt.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);

        weatherRefreshBtn = Ui.text(c, "\u21BB", dpx(18f), Ui.MEDIUM, Ui.TEXT_SUB);
        weatherRefreshBtn.setBackground(Ui.circle(Ui.TILE));
        weatherRefreshBtn.setContentDescription("Refresh weather");
        weatherRefreshBtn.setOnClickListener(v -> {
            Haptics.play(getContext(), "tick");
            if (!DockPrefs.hasLocation(getContext())) {
                listener.onOpenDockSettings();
                return;
            }
            weatherRefreshBtn.animate().cancel();
            weatherRefreshBtn.animate().rotationBy(360f).setDuration(420L).setInterpolator(Ui.EMPHASIZED).start();
            listener.onRefreshWeather();
        });
        Ui.noFocus(weatherRefreshBtn);
        Ui.springTouch(weatherRefreshBtn);
        wHdr.addView(weatherRefreshBtn, new LayoutParams(dpx(34), dpx(34)));
        wBox.addView(wHdr, new LayoutParams(-1, -2));

        weatherTemp = Ui.text(c, "--°", dpx(78f), Ui.REGULAR, Ui.TEXT);
        weatherTemp.setGravity(Gravity.START);
        weatherTemp.setFontFeatureSettings("tnum");
        weatherTemp.setLetterSpacing(-0.03f);
        LayoutParams wtLp = new LayoutParams(-2, -2);
        wtLp.topMargin = dpx(6);
        wBox.addView(weatherTemp, wtLp);

        weatherCond = Ui.text(c, "Tap to set location", dpx(19f), Ui.MEDIUM, Ui.PRIMARY);
        weatherCond.setGravity(Gravity.START);
        weatherCond.setSingleLine(true);
        weatherCond.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams wcLp = new LayoutParams(-1, -2);
        wcLp.topMargin = dpx(4);
        wBox.addView(weatherCond, wcLp);

        weatherHiLo = Ui.text(c, "", dpx(16f), Ui.MEDIUM, Ui.TEXT_SUB);
        weatherHiLo.setGravity(Gravity.START);
        LayoutParams whLp = new LayoutParams(-1, -2);
        whLp.topMargin = dpx(10);
        wBox.addView(weatherHiLo, whLp);

        weatherCity = Ui.text(c, "Controls → Dock", dpx(14f), Ui.REGULAR, Ui.GREY);
        weatherCity.setGravity(Gravity.START);
        weatherCity.setSingleLine(true);
        weatherCity.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams wciLp = new LayoutParams(-1, -2);
        wciLp.topMargin = dpx(4);
        wBox.addView(weatherCity, wciLp);

        wBox.setOnClickListener(v -> {
            if (!DockPrefs.hasLocation(getContext())) {
                Haptics.play(getContext(), "tick");
                listener.onOpenDockSettings();
            }
        });
        Ui.noFocus(wBox);
        weatherCard = wBox;

        leftPane.addView(clockCard, new FrameLayout.LayoutParams(-1, -1));
        leftPane.addView(calendarCard, new FrameLayout.LayoutParams(-1, -1));
        leftPane.addView(weatherCard, new FrameLayout.LayoutParams(-1, -1));
        leftPane.addView(miniClockBar, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP | Gravity.START));

        // Vertical carousel page indicator dots on far-left edge
        dotRail = new LinearLayout(c);
        dotRail.setOrientation(VERTICAL);
        dotRail.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams drLp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_VERTICAL | Gravity.START);
        drLp.leftMargin = dpx(10);
        leftPane.addView(dotRail, drLp);

        addView(leftPane, new LayoutParams(0, -1, 1f));

        // ---- Center Vertical Split Divider ----
        View divider = new View(c);
        divider.setBackgroundColor(Ui.withAlpha(Ui.TEXT, 0.10f));
        LayoutParams divLp = new LayoutParams(Math.max(1, dpx(1)), -1);
        divLp.topMargin = dpx(36);
        divLp.bottomMargin = dpx(36);
        addView(divider, divLp);

        // ---- Right Half (50%): Floating Dancing Gemini Charm ----
        FrameLayout rightPane = new FrameLayout(c);
        rightPane.setClipChildren(false);
        rightPane.setClipToPadding(false);

        dockOrb = new OrbView(c, dpx(76f));
        dockOrb.setOnClickListener(v -> listener.onInvokeGeminiLive());
        dockOrb.setContentDescription("Open Gemini Live");
        Ui.noFocus(dockOrb);
        rightPane.addView(dockOrb, new FrameLayout.LayoutParams(-1, -1));

        // Optional compact Gemini notification speech bubble in Dock Mode
        dockBubble = new LinearLayout(c);
        dockBubble.setOrientation(HORIZONTAL);
        dockBubble.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bbg = Ui.rounded(0xEE122640, dpx(18f));
        bbg.setStroke(Math.max(1, dpx(1.5f)), Ui.withAlpha(Ui.PRIMARY, 0.55f));
        dockBubble.setBackground(bbg);
        dockBubble.setPadding(dpx(12), dpx(8), dpx(8), dpx(8));
        ImageView sp = Ui.icon(c, R.drawable.ic_sparkle, Ui.PRIMARY, dpx(16));
        LayoutParams spLp = new LayoutParams(dpx(16), dpx(16));
        spLp.rightMargin = dpx(7);
        dockBubble.addView(sp, spLp);
        dockBubbleText = Ui.text(c, "", dpx(14f), Ui.MEDIUM, Ui.TEXT);
        dockBubbleText.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        dockBubbleText.setMaxLines(2);
        dockBubbleText.setEllipsize(TextUtils.TruncateAt.END);
        dockBubble.addView(dockBubbleText, new LayoutParams(0, -2, 1f));
        TextView closeX = Ui.text(c, "\u00D7", dpx(18f), Ui.MEDIUM, Ui.TEXT_SUB);
        closeX.setPadding(dpx(6), 0, dpx(4), 0);
        closeX.setOnClickListener(v -> { Haptics.play(getContext(), "tick"); listener.onDismissGeminiNotice(); });
        Ui.noFocus(closeX);
        dockBubble.addView(closeX, new LayoutParams(-2, -2));
        dockBubble.setOnClickListener(v -> { Haptics.play(getContext(), "tick"); listener.onOpenGeminiNotice(); });
        Ui.noFocus(dockBubble);
        Ui.springTouch(dockBubble);
        dockBubble.setVisibility(GONE);
        FrameLayout.LayoutParams dbLp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        dbLp.topMargin = dpx(14);
        dbLp.leftMargin = dpx(14);
        dbLp.rightMargin = dpx(14);
        rightPane.addView(dockBubble, dbLp);

        // Whisper-subtle bottom-right battery + dock settings tap target
        LinearLayout corner = new LinearLayout(c);
        corner.setOrientation(HORIZONTAL);
        corner.setGravity(Gravity.CENTER_VERTICAL);
        corner.setPadding(dpx(10), dpx(6), dpx(16), dpx(12));
        batteryGlyph = new BatteryGlyph(c);
        corner.addView(batteryGlyph, new LayoutParams(dpx(22), dpx(11)));
        batteryText = Ui.text(c, "", dpx(15f), Ui.MEDIUM, Ui.withAlpha(Ui.SECONDARY, 0.80f));
        batteryText.setPadding(dpx(6), 0, 0, 0);
        corner.addView(batteryText);
        corner.setOnClickListener(v -> { Haptics.play(getContext(), "tick"); listener.onOpenDockSettings(); });
        Ui.noFocus(corner);
        rightPane.addView(corner, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END));

        addView(rightPane, new LayoutParams(0, -1, 1f));

        reloadConfig(false);
    }

    private int dpx(float px) {
        return Math.max(1, Math.round(px * scale));
    }

    void setActive(boolean on) {
        active = on;
        dockOrb.setActive(on);
        if (on) {
            dockOrb.setState(charging ? OrbView.State.CHARGING : OrbView.State.IDLE);
            dockOrb.pulseOnWake();
            reloadConfig(false);
            scheduleAutoCycle();
        } else {
            handler.removeCallbacks(autoCycle);
        }
    }

    void setOrbConnecting() {
        dockOrb.setState(OrbView.State.CONNECTING);
    }

    void syncOrbState(boolean isCharging) {
        this.charging = isCharging;
        dockOrb.setState(isCharging ? OrbView.State.CHARGING : OrbView.State.IDLE);
    }

    void setBattery(int pct, int color, boolean isCharging) {
        this.charging = isCharging;
        batteryText.setText(pct + "%");
        batteryText.setTextColor(Ui.withAlpha(color, 0.82f));
        batteryGlyph.set(pct / 100f, color, isCharging);
        dockOrb.setState(isCharging ? OrbView.State.CHARGING : OrbView.State.IDLE);
    }

    void setGeminiBubble(String body) {
        if (body == null || body.isEmpty()) {
            dockBubble.setVisibility(GONE);
            dockOrb.animate().translationY(0f).setDuration(200L).start();
            return;
        }
        dockBubbleText.setText(body);
        dockBubble.setVisibility(VISIBLE);
        dockOrb.animate().translationY(dpx(18f)).setDuration(200L).start();
    }

    void reloadConfig(boolean resetIndex) {
        enabledWidgets = DockPrefs.enabledWidgets(getContext());
        if (resetIndex || currentIdx >= enabledWidgets.size()) currentIdx = 0;
        showCurrentWidget(0, false);
        rebuildDots();
        if (active) scheduleAutoCycle();
    }

    void stepWidget(int dir, boolean manual) {
        if (enabledWidgets.size() <= 1) return;
        currentIdx = DockPolicy.stepWidget(currentIdx, dir, enabledWidgets.size());
        showCurrentWidget(dir, true);
        rebuildDots();
        if (manual) scheduleAutoCycle();
    }

    void refreshData(ExecutorService bg) {
        refreshData(bg, false);
    }

    void refreshWeatherNow(ExecutorService bg) {
        final Context app = getContext().getApplicationContext();
        bg.execute(() -> {
            DockPrefs.WeatherSnapshot weather = WeatherClient.fetch(app, true);
            handler.post(() -> updateWeather(weather));
        });
    }

    private void refreshData(ExecutorService bg, boolean forceWeather) {
        final Context app = getContext().getApplicationContext();
        bg.execute(() -> {
            String alarm = Glance.nextAlarm(app);
            boolean silent = alarm != null && Glance.alarmIsSilent(app);
            List<Glance.EventItem> events = Glance.upcomingEvents(app, 3);
            DockPrefs.WeatherSnapshot weather = WeatherClient.fetch(app, forceWeather);
            handler.post(() -> {
                updateAlarm(alarm, silent);
                updateCalendar(events);
                updateWeather(weather);
            });
        });
    }

    private void updateAlarm(String alarm, boolean silent) {
        if (alarm == null) {
            clockAlarmText.setText("No alarm");
            clockAlarmText.setTextColor(Ui.GREY);
        } else {
            clockAlarmText.setText(silent ? alarm + " · muted" : alarm);
            clockAlarmText.setTextColor(silent ? Ui.AMBER_TONAL : Ui.TEXT);
        }
    }

    private void updateCalendar(List<Glance.EventItem> events) {
        calendarList.removeAllViews();
        Context c = getContext();
        if (events == null || events.isEmpty()) {
            TextView empty = Ui.text(c, "Clear schedule", dpx(18f), Ui.MEDIUM, Ui.TEXT_SUB);
            empty.setGravity(Gravity.START);
            empty.setBackground(Ui.rounded(Ui.TILE, dpx(18f)));
            empty.setPadding(dpx(16), dpx(16), dpx(16), dpx(16));
            calendarList.addView(empty, new LayoutParams(-1, -2));
            return;
        }
        for (int i = 0; i < events.size(); i++) {
            Glance.EventItem ev = events.get(i);
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(VERTICAL);
            row.setBackground(Ui.rounded(Ui.TILE, dpx(18f)));
            row.setPadding(dpx(14), dpx(10), dpx(14), dpx(10));

            TextView when = Ui.text(c, ev.timeLabel, dpx(13f), Ui.MEDIUM, Ui.PRIMARY);
            when.setGravity(Gravity.START);
            when.setSingleLine(true);
            row.addView(when);

            TextView title = Ui.text(c, ev.title, dpx(16f), Ui.MEDIUM, Ui.TEXT);
            title.setGravity(Gravity.START);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setPadding(0, dpx(2), 0, 0);
            row.addView(title);

            LayoutParams lp = new LayoutParams(-1, -2);
            if (i > 0) lp.topMargin = dpx(8);
            calendarList.addView(row, lp);
        }
    }

    private void updateWeather(DockPrefs.WeatherSnapshot w) {
        if (w == null) {
            weatherTemp.setText("--°");
            weatherCond.setText("Tap to set location");
            weatherHiLo.setText("");
            weatherCity.setText("Controls → Dock");
            return;
        }
        String unit = w.fahrenheit ? "°F" : "°C";
        weatherTemp.setText(w.temp + "°");
        weatherCond.setText(w.condition);
        weatherHiLo.setText("H: " + w.high + unit + "  ·  L: " + w.low + unit);
        weatherCity.setText(w.city == null || w.city.isEmpty() ? "Local weather" : w.city);
    }

    private View cardFor(String id) {
        if (DockPrefs.WIDGET_CALENDAR.equals(id)) return calendarCard;
        if (DockPrefs.WIDGET_WEATHER.equals(id)) return weatherCard;
        return clockCard;
    }

    private void showCurrentWidget(int dir, boolean animate) {
        String activeId = enabledWidgets.get(currentIdx);
        View target = cardFor(activeId);
        boolean showMiniClock = !DockPrefs.WIDGET_CLOCK.equals(activeId);

        if (animate) {
            miniClockBar.animate().cancel();
            if (showMiniClock) {
                if (miniClockBar.getVisibility() != VISIBLE) {
                    miniClockBar.setAlpha(0f);
                    miniClockBar.setVisibility(VISIBLE);
                }
                miniClockBar.animate().alpha(1f).setDuration(200L).start();
            } else if (miniClockBar.getVisibility() == VISIBLE) {
                miniClockBar.animate().alpha(0f).setDuration(150L)
                        .withEndAction(() -> miniClockBar.setVisibility(GONE)).start();
            }
        } else {
            miniClockBar.setVisibility(showMiniClock ? VISIBLE : GONE);
            miniClockBar.setAlpha(showMiniClock ? 1f : 0f);
        }

        View[] all = {clockCard, calendarCard, weatherCard};
        float slide = dpx(44f) * (dir == 0 ? 1 : dir);
        for (View v : all) {
            v.animate().cancel();
            if (v == target) {
                v.setVisibility(VISIBLE);
                if (animate) {
                    v.setAlpha(0f);
                    v.setTranslationY(slide);
                    v.animate().alpha(1f).translationY(0f).setDuration(240L)
                            .setInterpolator(Ui.EMPHASIZED).start();
                } else {
                    v.setAlpha(1f);
                    v.setTranslationY(0f);
                }
            } else if (v.getVisibility() == VISIBLE) {
                if (animate) {
                    v.animate().alpha(0f).translationY(-slide).setDuration(170L)
                            .setInterpolator(Ui.EMPHASIZED)
                            .withEndAction(() -> { v.setVisibility(GONE); v.setTranslationY(0f); }).start();
                } else {
                    v.setVisibility(GONE);
                    v.setAlpha(0f);
                    v.setTranslationY(0f);
                }
            }
        }
    }

    private void rebuildDots() {
        dotRail.removeAllViews();
        if (enabledWidgets.size() <= 1) {
            dotRail.setVisibility(GONE);
            return;
        }
        dotRail.setVisibility(VISIBLE);
        for (int i = 0; i < enabledWidgets.size(); i++) {
            boolean cur = i == currentIdx;
            View dot = new View(getContext());
            dot.setBackground(Ui.rounded(cur ? Ui.PRIMARY : Ui.withAlpha(Ui.TEXT, 0.24f), dpx(3f)));
            LayoutParams lp = new LayoutParams(dpx(5), cur ? dpx(16) : dpx(5));
            if (i > 0) lp.topMargin = dpx(6);
            dotRail.addView(dot, lp);
        }
    }

    private void scheduleAutoCycle() {
        handler.removeCallbacks(autoCycle);
        int mins = DockPrefs.cycleMinutes(getContext());
        if (active && mins > 0 && enabledWidgets.size() > 1) {
            handler.postDelayed(autoCycle, mins * 60_000L);
        }
    }

    private boolean handleCarouselIntercept(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                swipeStartX = e.getX();
                swipeStartY = e.getY();
                swipeConsumed = false;
                return false;
            case MotionEvent.ACTION_MOVE:
                float dy = e.getY() - swipeStartY;
                float dx = Math.abs(e.getX() - swipeStartX);
                if (!swipeConsumed && Math.abs(dy) > dpx(26f) && Math.abs(dy) > 1.2f * dx) {
                    swipeConsumed = true;
                    leftPane.cancelLongPress();
                    stepWidget(dy < 0 ? 1 : -1, true);
                    return true;
                }
                return false;
            default:
                return false;
        }
    }

    private boolean handleCarouselTouch(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                swipeStartX = e.getX();
                swipeStartY = e.getY();
                swipeConsumed = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!swipeConsumed) {
                    float dy = e.getY() - swipeStartY;
                    float dx = Math.abs(e.getX() - swipeStartX);
                    if (Math.abs(dy) > dpx(26f) && Math.abs(dy) > 1.2f * dx) {
                        swipeConsumed = true;
                        stepWidget(dy < 0 ? 1 : -1, true);
                    }
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                boolean taken = swipeConsumed;
                swipeConsumed = false;
                return taken;
            default:
                return swipeConsumed;
        }
    }
}
