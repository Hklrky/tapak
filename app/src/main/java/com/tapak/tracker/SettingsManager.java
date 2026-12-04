package com.tapak.tracker;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Semua preferensi pengguna di satu tempat (sebelumnya tersebar / hardcode
 * di MainActivity). Nilai default aman bila key belum ada.
 *
 * Fitur yang dikendalikan: unit metrik/imperial, tema gelap/terang + warna
 * aksen, voice feedback, hemat baterai, peta malam, cache offline, auto-pause,
 * target harian/bulanan, pengingat olahraga.
 */
public class SettingsManager {

    public static final String PREFS = "TAPAK_SETTINGS";
    public static final String THEME_DARK = "dark";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_SYSTEM = "system";

    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        // Pakai applicationContext agar tidak menahan Activity (memory leak).
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // --- Unit ---
    public boolean isImperial() {
        return prefs.getBoolean("unit_imperial", false);
    }

    public void setImperial(boolean v) {
        prefs.edit().putBoolean("unit_imperial", v).apply();
    }

    /** Label jarak sesuai unit: "km" atau "mi". */
    public String distanceUnit() {
        return isImperial() ? "mi" : "km";
    }

    public double toDisplayDistance(double km) {
        return isImperial() ? km * 0.621371 : km;
    }

    // --- Tema ---
    public String theme() {
        return prefs.getString("theme", THEME_DARK);
    }

    public void setTheme(String t) {
        prefs.edit().putString("theme", t).apply();
    }

    /** Warna aksen: "lime" (default, senada Kebell), "orange", "blue". */
    public String accent() {
        return prefs.getString("accent", "lime");
    }

    public void setAccent(String a) {
        prefs.edit().putString("accent", a).apply();
    }

    public boolean nightMap() {
        return prefs.getBoolean("night_map", false);
    }

    public void setNightMap(boolean v) {
        prefs.edit().putBoolean("night_map", v).apply();
    }

    // --- Pelacakan ---
    public boolean voiceFeedback() {
        return prefs.getBoolean("voice_feedback", true);
    }

    public void setVoiceFeedback(boolean v) {
        prefs.edit().putBoolean("voice_feedback", v).apply();
    }

    public boolean batterySaver() {
        return prefs.getBoolean("battery_saver", false);
    }

    public void setBatterySaver(boolean v) {
        prefs.edit().putBoolean("battery_saver", v).apply();
    }

    public boolean autoPause() {
        return prefs.getBoolean("auto_pause", true);
    }

    public void setAutoPause(boolean v) {
        prefs.edit().putBoolean("auto_pause", v).apply();
    }

    public boolean offlineMap() {
        return prefs.getBoolean("offline_map", true);
    }

    public void setOfflineMap(boolean v) {
        prefs.edit().putBoolean("offline_map", v).apply();
    }

    /** Berat badan (kg) untuk kalori yang lebih akurat; 0 = pakai rumus lama. */
    public float weightKg() {
        return prefs.getFloat("weight_kg", 70f);
    }

    public void setWeightKg(float kg) {
        if (kg > 20 && kg < 300) prefs.edit().putFloat("weight_kg", kg).apply();
    }

    // --- Target ---
    public double dailyGoalKm() {
        return Double.longBitsToDouble(prefs.getLong("daily_goal_km_bits",
                Double.doubleToLongBits(5.0)));
    }

    public void setDailyGoalKm(double km) {
        prefs.edit().putLong("daily_goal_km_bits", Double.doubleToLongBits(km)).apply();
    }

    public double monthlyGoalKm() {
        return Double.longBitsToDouble(prefs.getLong("monthly_goal_km_bits",
                Double.doubleToLongBits(100.0)));
    }

    public void setMonthlyGoalKm(double km) {
        prefs.edit().putLong("monthly_goal_km_bits", Double.doubleToLongBits(km)).apply();
    }

    // --- Pengingat ---
    public boolean reminderEnabled() {
        return prefs.getBoolean("reminder_enabled", false);
    }

    public void setReminderEnabled(boolean v) {
        prefs.edit().putBoolean("reminder_enabled", v).apply();
    }

    public int reminderHour() {
        return prefs.getInt("reminder_hour", 7);
    }

    public void setReminderHour(int h) {
        prefs.edit().putInt("reminder_hour", Math.max(0, Math.min(23, h))).apply();
    }

    // --- Update ---
    public long lastUpdateCheckMs() {
        return prefs.getLong("last_update_check_ms", 0);
    }

    public void setLastUpdateCheckMs(long ms) {
        prefs.edit().putLong("last_update_check_ms", ms).apply();
    }

    /** Versi yang sudah diabaikan pengguna ("Nanti") — jangan ganggu lagi untuk versi itu. */
    public String ignoredUpdateVersion() {
        return prefs.getString("ignored_update_version", "");
    }

    public void setIgnoredUpdateVersion(String v) {
        prefs.edit().putString("ignored_update_version", v == null ? "" : v).apply();
    }
}
