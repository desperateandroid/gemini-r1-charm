package com.charm.launcher;

public final class DockPolicyTest {
    public static void main(String[] args) {
        // Portrait upright
        assert DockPolicy.classifyOrientation(0.2f, 9.5f, 1.5f, DockPolicy.ORIENT_PORTRAIT)
                == DockPolicy.ORIENT_PORTRAIT;

        // Cassette-case landscape resting on left edge with slight upward tilt (~30 degrees -> az ~ 4.9)
        assert DockPolicy.classifyOrientation(8.4f, 0.3f, 4.9f, DockPolicy.ORIENT_PORTRAIT)
                == DockPolicy.ORIENT_LANDSCAPE_LEFT;

        // Cassette-case landscape resting on left edge with steeper tilt (~45 degrees -> az ~ 6.9)
        assert DockPolicy.classifyOrientation(6.8f, 0.5f, 6.9f, DockPolicy.ORIENT_PORTRAIT)
                == DockPolicy.ORIENT_LANDSCAPE_LEFT;

        // Landscape resting on right edge with upward tilt
        assert DockPolicy.classifyOrientation(-8.1f, -0.2f, 5.2f, DockPolicy.ORIENT_PORTRAIT)
                == DockPolicy.ORIENT_LANDSCAPE_RIGHT;

        // Lying nearly flat on table -> ambiguous (-1), keep current orientation
        assert DockPolicy.classifyOrientation(0.5f, 0.4f, 9.7f, DockPolicy.ORIENT_LANDSCAPE_LEFT) == -1;
        assert DockPolicy.classifyOrientation(3.5f, 0.2f, 9.1f, DockPolicy.ORIENT_PORTRAIT) == -1;

        // Diagonal ambiguous tilt -> -1
        assert DockPolicy.classifyOrientation(5.6f, 5.5f, 2.0f, DockPolicy.ORIENT_PORTRAIT) == -1;

        // Landscape helper
        assert !DockPolicy.isLandscape(DockPolicy.ORIENT_PORTRAIT);
        assert DockPolicy.isLandscape(DockPolicy.ORIENT_LANDSCAPE_LEFT);
        assert DockPolicy.isLandscape(DockPolicy.ORIENT_LANDSCAPE_RIGHT);

        // Carousel wrapping
        assert DockPolicy.stepWidget(0, 1, 3) == 1;
        assert DockPolicy.stepWidget(2, 1, 3) == 0;
        assert DockPolicy.stepWidget(0, -1, 3) == 2;
        assert DockPolicy.stepWidget(0, 1, 1) == 0;

        // WMO weather labels
        assert DockPolicy.weatherLabel(0).equals("Clear");
        assert DockPolicy.weatherLabel(2).equals("Partly cloudy");
        assert DockPolicy.weatherLabel(45).equals("Foggy");
        assert DockPolicy.weatherLabel(63).equals("Rain");
        assert DockPolicy.weatherLabel(73).equals("Snow");
        assert DockPolicy.weatherLabel(95).equals("Thunderstorm");

        // Flip face-down detection
        assert DockPolicy.isFaceDown(0.2f, -0.3f, -9.6f);
        assert !DockPolicy.isFaceDown(0.2f, -0.3f, 9.6f);   // face-up
        assert !DockPolicy.isFaceDown(8.4f, 0.2f, -4.5f);   // tilted side
        assert !DockPolicy.isFaceDown(0.1f, 9.5f, -1.0f);   // portrait upright

        // Nightstand schedule (midnight wrap 22..7)
        assert DockPolicy.isNightHour(22, 22, 7);
        assert DockPolicy.isNightHour(23, 22, 7);
        assert DockPolicy.isNightHour(0, 22, 7);
        assert DockPolicy.isNightHour(6, 22, 7);
        assert !DockPolicy.isNightHour(7, 22, 7);
        assert !DockPolicy.isNightHour(14, 22, 7);
        assert !DockPolicy.isNightHour(21, 22, 7);

        // Weather mood colors
        assert DockPolicy.weatherMoodColor(0) == 0xFFFFC14D;
        assert DockPolicy.weatherMoodColor(61) == 0xFF38BDF8;
        assert DockPolicy.weatherMoodColor(73) == 0xFFC2E7FF;
        assert DockPolicy.weatherMoodColor(95) == 0xFF9B7BFF;

        // Weather atmospheric orb styles
        assert DockPolicy.weatherStyle(0) == DockPolicy.WEATHER_SUNNY;
        assert DockPolicy.weatherStyle(1) == DockPolicy.WEATHER_SUNNY;
        assert DockPolicy.weatherStyle(2) == DockPolicy.WEATHER_CLOUDY;
        assert DockPolicy.weatherStyle(45) == DockPolicy.WEATHER_CLOUDY;
        assert DockPolicy.weatherStyle(63) == DockPolicy.WEATHER_RAIN;
        assert DockPolicy.weatherStyle(81) == DockPolicy.WEATHER_RAIN;
        assert DockPolicy.weatherStyle(73) == DockPolicy.WEATHER_SNOW;
        assert DockPolicy.weatherStyle(95) == DockPolicy.WEATHER_STORM;

        System.out.println("43 Dock policy assertions passed");
    }
}
