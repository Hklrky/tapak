package com.tapak.tracker;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * v2.2.0 (fitur 15 & 28) — Cuaca saat ini di layar rekam + pengingat
 * cerdas berbasis cuaca. Memakai Open-Meteo (gratis, tanpa API key):
 * suhu, kode cuaca WMO, kelembapan, kecepatan angin. Dipanggil di
 * thread latar; hasil dikembalikan ke thread UI lewat Handler.
 */
public final class WeatherManager {

    private WeatherManager() {
    }

    public static class Weather {
        public double tempC;
        public int code;
        public double humidity;
        public double windKmh;
        public String description;

        public boolean isRaining() {
            return code == 51 || code == 53 || code == 55 || code == 61 || code == 63
                    || code == 65 || code == 66 || code == 67 || code == 80 || code == 81
                    || code == 82 || code == 95 || code == 96 || code == 99;
        }

        public String summary() {
            return String.format(Locale.US, "%s, %.0f°C • Angin %.0f km/jam",
                    description != null ? description : "-", tempC, windKmh);
        }
    }

    public interface WeatherListener {
        void onWeather(Weather w);
        void onError(String message);
    }

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** Kode cuaca WMO -> Bahasa Indonesia. */
    public static String describeCode(int code) {
        switch (code) {
            case 0:
                return "Cerah";
            case 1:
                return "Cerah berawan";
            case 2:
                return "Berawan";
            case 3:
                return "Mendung";
            case 45:
            case 48:
                return "Berkabut";
            case 51:
            case 53:
            case 55:
                return "Gerimis";
            case 56:
            case 57:
                return "Gerimis membeku";
            case 61:
                return "Hujan ringan";
            case 63:
                return "Hujan sedang";
            case 65:
                return "Hujan lebat";
            case 66:
            case 67:
                return "Hujan es";
            case 71:
            case 73:
            case 75:
            case 77:
                return "Salju";
            case 80:
            case 81:
            case 82:
                return "Hujan deras";
            case 85:
            case 86:
                return "Hujan salju";
            case 95:
                return "Badai petir";
            case 96:
            case 99:
                return "Badai petir + es";
            default:
                return "Tidak diketahui";
        }
    }

    public static void fetch(double lat, double lon, WeatherListener listener) {
        EXEC.execute(() -> {
            HttpURLConnection conn = null;
            try {
                String urlStr = String.format(Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                                + "&current=temperature_2m,weather_code,relative_humidity_2m,wind_speed_10m"
                                + "&timezone=auto",
                        lat, lon);
                conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestMethod("GET");
                int code = conn.getResponseCode();
                if (code != 200) throw new Exception("HTTP " + code);
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                }
                JSONObject cur = new JSONObject(sb.toString()).getJSONObject("current");
                Weather w = new Weather();
                w.tempC = cur.optDouble("temperature_2m", 0);
                w.code = cur.optInt("weather_code", -1);
                w.humidity = cur.optDouble("relative_humidity_2m", 0);
                w.windKmh = cur.optDouble("wind_speed_10m", 0);
                w.description = describeCode(w.code);
                MAIN.post(() -> {
                    if (listener != null) listener.onWeather(w);
                });
            } catch (Exception e) {
                MAIN.post(() -> {
                    if (listener != null) listener.onError(e.getMessage());
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }
}
