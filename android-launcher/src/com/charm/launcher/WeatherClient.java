package com.charm.launcher;

import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.util.Log;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.SocketException;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Zero-dependency Open-Meteo weather + geocoding client for Landscape Dock Mode. */
final class WeatherClient {
    private WeatherClient() {}

    private static final String TAG = "CharmWeather";
    private static final long CACHE_TTL_MS = 25 * 60_000L;

    static final class CityOption {
        final String label;
        final double lat, lon;
        CityOption(String label, double lat, double lon) {
            this.label = label; this.lat = lat; this.lon = lon;
        }
    }

    static final class SearchResult {
        final List<CityOption> cities;
        final boolean networkBlocked;
        final String error;

        SearchResult(List<CityOption> cities, boolean networkBlocked, String error) {
            this.cities = cities;
            this.networkBlocked = networkBlocked;
            this.error = error;
        }
    }

    /** Searches Open-Meteo Geocoding API by city name or postal/ZIP code (up to 5 matches). Call off main thread. */
    static SearchResult searchCities(String query) {
        List<CityOption> out = new ArrayList<>();
        if (query == null || query.trim().isEmpty()) {
            return new SearchResult(out, false, "Enter a city or ZIP code");
        }
        try {
            String q = URLEncoder.encode(query.trim(), "UTF-8");
            String body = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=" + q
                    + "&count=5&language=en&format=json");
            JSONObject root = new JSONObject(body);
            JSONArray results = root.optJSONArray("results");
            if (results != null) {
                for (int i = 0; i < results.length(); i++) {
                    JSONObject r = results.getJSONObject(i);
                    String name = r.optString("name", "").trim();
                    String admin = r.optString("admin1", "").trim();
                    String cc = r.optString("country_code", "").trim();
                    double lat = r.getDouble("latitude");
                    double lon = r.getDouble("longitude");
                    if (name.isEmpty()) continue;
                    StringBuilder lbl = new StringBuilder(name);
                    if (!admin.isEmpty() && !admin.equalsIgnoreCase(name)) lbl.append(", ").append(admin);
                    if (!cc.isEmpty()) lbl.append(" (").append(cc).append(")");
                    out.add(new CityOption(lbl.toString(), lat, lon));
                }
            }
            if (out.isEmpty()) return new SearchResult(out, false, "No matching city found");
            return new SearchResult(out, false, null);
        } catch (IOException e) {
            Log.w(TAG, "city search failed", e);
            String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase(Locale.ROOT);
            boolean blocked = (e instanceof SocketException)
                    || msg.contains("eperm") || msg.contains("eacces")
                    || msg.contains("permission denied") || msg.contains("operation not permitted");
            return new SearchResult(out, blocked,
                    blocked ? "Network access is blocked for Charm" : "Could not reach weather service");
        } catch (Exception e) {
            Log.w(TAG, "city parse failed", e);
            return new SearchResult(out, false, "Weather lookup error");
        }
    }

    /** Returns cached weather if fresh, otherwise fetches live weather from Open-Meteo. Call off main thread. */
    static DockPrefs.WeatherSnapshot fetch(Context c, boolean force) {
        DockPrefs.WeatherSnapshot cached = DockPrefs.cachedWeather(c);
        if (!force && cached != null && System.currentTimeMillis() - cached.fetchedAt < CACHE_TTL_MS) {
            return cached;
        }
        double lat, lon;
        if (DockPrefs.hasLocation(c)) {
            lat = DockPrefs.weatherLat(c);
            lon = DockPrefs.weatherLon(c);
        } else {
            Location loc = lastKnownLocation(c);
            if (loc == null) return cached;
            lat = loc.getLatitude();
            lon = loc.getLongitude();
            DockPrefs.saveLocation(c, "Local", lat, lon);
        }
        boolean fahr = DockPrefs.useFahrenheit(c);
        String unit = fahr ? "fahrenheit" : "celsius";
        String url = String.format(Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                        + "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min"
                        + "&temperature_unit=%s&timezone=auto&forecast_days=1",
                lat, lon, unit);
        try {
            String body = httpGet(url);
            JSONObject root = new JSONObject(body);
            JSONObject cur = root.getJSONObject("current");
            int temp = (int) Math.round(cur.getDouble("temperature_2m"));
            int code = cur.getInt("weather_code");
            int high = temp, low = temp;
            JSONObject daily = root.optJSONObject("daily");
            if (daily != null) {
                JSONArray hiArr = daily.optJSONArray("temperature_2m_max");
                JSONArray loArr = daily.optJSONArray("temperature_2m_min");
                if (hiArr != null && hiArr.length() > 0) high = (int) Math.round(hiArr.getDouble(0));
                if (loArr != null && loArr.length() > 0) low = (int) Math.round(loArr.getDouble(0));
            }
            DockPrefs.saveWeather(c, temp, high, low, code, fahr);
            return DockPrefs.cachedWeather(c);
        } catch (Exception e) {
            Log.w(TAG, "weather fetch failed", e);
            return cached;
        }
    }

    private static Location lastKnownLocation(Context c) {
        if (c.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return null;
        }
        try {
            LocationManager lm = c.getSystemService(LocationManager.class);
            if (lm == null) return null;
            Location best = null;
            for (String p : lm.getProviders(true)) {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
            return best;
        } catch (Exception e) {
            return null;
        }
    }

    private static String httpGet(String urlStr) throws IOException {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(7000);
            conn.setReadTimeout(7000);
            conn.setRequestProperty("User-Agent", "GeminiCharm-R1");
            int code = conn.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                return sb.toString();
            }
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
