package com.tapak.tracker;

/**
 * v2.2.0 (fitur 21) — Penasihat pemulihan: perkiraan jam istirahat
 * yang disarankan setelah satu aktivitas, dari beban latihan
 * (jarak x intensitas). Ditampilkan setelah aktivitas disimpan.
 * Ini saran umum, bukan nasihat medis.
 */
public final class RecoveryAdvisor {

    private RecoveryAdvisor() {
    }

    /** Jam pemulihan yang disarankan (6–72 jam). */
    public static int recoveryHours(double distanceKm, long durationSec, int avgHr, int maxHr) {
        double load = distanceKm * 2.0 + (durationSec / 3600.0) * 10.0;
        if (maxHr > 0 && avgHr > 0) {
            double intensity = (double) avgHr / maxHr; // 0..1
            load *= (0.7 + intensity * 0.8);
        }
        int hours = (int) Math.round(6 + load);
        if (hours < 6) hours = 6;
        if (hours > 72) hours = 72;
        return hours;
    }

    public static String adviceText(double distanceKm, long durationSec, int avgHr, int maxHr) {
        int hours = recoveryHours(distanceKm, durationSec, avgHr, maxHr);
        String level;
        String tip;
        if (hours <= 12) {
            level = "Ringan";
            tip = "Istirahat semalam cukup. Besok boleh lari santai lagi.";
        } else if (hours <= 24) {
            level = "Sedang";
            tip = "Istirahat 1 hari penuh, minum cukup, dan tidur yang baik.";
        } else if (hours <= 48) {
            level = "Berat";
            tip = "Beri tubuh 2 hari. Jalan santai atau peregangan saja.";
        } else {
            level = "Sangat berat";
            tip = "Pemulihan 2–3 hari. Bila masih pegal/lelah, tambah 1 hari lagi.";
        }
        return "Pemulihan: " + level + " — istirahat ±" + hours + " jam. " + tip;
    }
}
