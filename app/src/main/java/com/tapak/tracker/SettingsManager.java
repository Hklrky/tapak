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

    // --- Profil lokal (v2.2.0: tanpa login — nama disimpan di HP) ---
    public String userName() {
        return prefs.getString("user_name", "Pelari TAPAK");
    }

    public void setUserName(String n) {
        prefs.edit().putString("user_name", n == null || n.trim().isEmpty() ? "Pelari TAPAK" : n.trim()).apply();
    }

    public int ageYears() {
        return prefs.getInt("age_years", 30);
    }

    public void setAgeYears(int age) {
        prefs.edit().putInt("age_years", Math.max(10, Math.min(90, age))).apply();
    }

    /** Detak maksimum = 220 - umur (dipakai zona detak jantung). */
    public int maxHr() {
        return 220 - ageYears();
    }

    /** Kontak darurat (nomor HP) untuk SOS. */
    public String sosContact() {
        return prefs.getString("sos_contact", "");
    }

    public void setSosContact(String phone) {
        prefs.edit().putString("sos_contact", phone == null ? "" : phone.trim()).apply();
    }

    // --- Sensor & latihan v2.2.0 ---
    public boolean hrSensorEnabled() {
        return prefs.getBoolean("hr_sensor_enabled", false);
    }

    public void setHrSensorEnabled(boolean v) {
        prefs.edit().putBoolean("hr_sensor_enabled", v).apply();
    }

    public int targetHrZone() {
        return prefs.getInt("target_hr_zone", 2);
    }

    public void setTargetHrZone(int z) {
        prefs.edit().putInt("target_hr_zone", Math.max(1, Math.min(5, z))).apply();
    }

    public boolean fallDetectionEnabled() {
        return prefs.getBoolean("fall_detection", false);
    }

    public void setFallDetectionEnabled(boolean v) {
        prefs.edit().putBoolean("fall_detection", v).apply();
    }

    public boolean autoLap() {
        return prefs.getBoolean("auto_lap", true);
    }

    public void setAutoLap(boolean v) {
        prefs.edit().putBoolean("auto_lap", v).apply();
    }

    public boolean smartBattery() {
        return prefs.getBoolean("smart_battery", false);
    }

    public void setSmartBattery(boolean v) {
        prefs.edit().putBoolean("smart_battery", v).apply();
    }

    public boolean autoNightMap() {
        return prefs.getBoolean("auto_night_map", false);
    }

    public void setAutoNightMap(boolean v) {
        prefs.edit().putBoolean("auto_night_map", v).apply();
    }

    public boolean treadmillMode() {
        return prefs.getBoolean("treadmill_mode", false);
    }

    public void setTreadmillMode(boolean v) {
        prefs.edit().putBoolean("treadmill_mode", v).apply();
    }

    public boolean heatmapEnabled() {
        return prefs.getBoolean("heatmap_enabled", false);
    }

    public void setHeatmapEnabled(boolean v) {
        prefs.edit().putBoolean("heatmap_enabled", v).apply();
    }

    public String mapLayer() {
        return prefs.getString("map_layer", MapLayerManager.LAYER_STREET);
    }

    public void setMapLayer(String layer) {
        prefs.edit().putString("map_layer", layer == null ? MapLayerManager.LAYER_STREET : layer).apply();
    }

    public boolean intervalEnabled() {
        return prefs.getBoolean("interval_enabled", false);
    }

    public void setIntervalEnabled(boolean v) {
        prefs.edit().putBoolean("interval_enabled", v).apply();
    }

    public int intervalWorkSec() {
        return prefs.getInt("interval_work_sec", 60);
    }

    public void setIntervalWorkSec(int s) {
        prefs.edit().putInt("interval_work_sec", Math.max(10, Math.min(900, s))).apply();
    }

    public int intervalRestSec() {
        return prefs.getInt("interval_rest_sec", 30);
    }

    public void setIntervalRestSec(int s) {
        prefs.edit().putInt("interval_rest_sec", Math.max(10, Math.min(900, s))).apply();
    }

    public int intervalRounds() {
        return prefs.getInt("interval_rounds", 8);
    }

    public void setIntervalRounds(int r) {
        prefs.edit().putInt("interval_rounds", Math.max(1, Math.min(30, r))).apply();
    }

    public boolean triathlonMode() {
        return prefs.getBoolean("triathlon_mode", false);
    }

    public void setTriathlonMode(boolean v) {
        prefs.edit().putBoolean("triathlon_mode", v).apply();
    }

    /** Pengumuman suara: pace tiap km (selain waktu/jarak). */
    public boolean voiceAnnouncePace() {
        return prefs.getBoolean("voice_announce_pace", true);
    }

    public void setVoiceAnnouncePace(boolean v) {
        prefs.edit().putBoolean("voice_announce_pace", v).apply();
    }

    /** Pengumuman suara: detak jantung tiap km (bila sensor terhubung). */
    public boolean voiceAnnounceHr() {
        return prefs.getBoolean("voice_announce_hr", false);
    }

    public void setVoiceAnnounceHr(boolean v) {
        prefs.edit().putBoolean("voice_announce_hr", v).apply();
    }

    /** Target tantangan mingguan (km) untuk papan peringkat lokal. */
    public double weeklyChallengeKm() {
        return Double.longBitsToDouble(prefs.getLong("weekly_challenge_km_bits",
                Double.doubleToLongBits(20.0)));
    }

    public void setWeeklyChallengeKm(double km) {
        prefs.edit().putLong("weekly_challenge_km_bits", Double.doubleToLongBits(km)).apply();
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
