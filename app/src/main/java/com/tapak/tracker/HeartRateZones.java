package com.tapak.tracker;

/**
 * v2.2.0 (fitur 2 & 3) — Zona detak jantung (5 zona, persentase dari
 * detak maksimum = 220 - umur) + zona pace (target pace per km).
 * Dipakai saat merekam: tampilkan zona saat ini, dan beri peringatan
 * suara bila keluar dari zona target yang dipilih di Pengaturan.
 */
public final class HeartRateZones {

    private HeartRateZones() {
    }

    public static final String[] ZONE_NAMES = {
            "Z1 Pemulihan", "Z2 Aerobik Ringan", "Z3 Tempo",
            "Z4 Ambang (Threshold)", "Z5 Maksimal"
    };

    /** Detak maksimum perkiraan (rumus klasik 220 - umur). */
    public static int maxHr(int ageYears) {
        if (ageYears < 10) ageYears = 10;
        if (ageYears > 90) ageYears = 90;
        return 220 - ageYears;
    }

    /** Zona 1..5 dari detak saat ini; 0 bila belum ada data. */
    public static int zoneOf(int bpm, int maxHr) {
        if (bpm <= 0 || maxHr <= 0) return 0;
        double pct = (bpm * 100.0) / maxHr;
        if (pct < 60) return 1;
        if (pct < 70) return 2;
        if (pct < 80) return 3;
        if (pct < 90) return 4;
        return 5;
    }

    public static String zoneName(int zone) {
        if (zone < 1 || zone > 5) return "-";
        return ZONE_NAMES[zone - 1];
    }

    /** Batas bawah-bawah zona (bpm) untuk ditampilkan di dialog profil. */
    public static String zoneRangeText(int zone, int maxHr) {
        if (zone < 1 || zone > 5 || maxHr <= 0) return "";
        int[][] pct = {{50, 60}, {60, 70}, {70, 80}, {80, 90}, {90, 100}};
        int lo = (int) Math.round(maxHr * pct[zone - 1][0] / 100.0);
        int hi = (int) Math.round(maxHr * pct[zone - 1][1] / 100.0);
        return lo + "–" + hi + " bpm";
    }

    /** True bila detak keluar dari zona target (untuk peringatan suara). */
    public static boolean outsideTargetZone(int bpm, int targetZone, int maxHr) {
        int z = zoneOf(bpm, maxHr);
        return z != 0 && z != targetZone;
    }

    /** Zona pace: 1 = santai, 2 = sedang, 3 = cepat, 4 = sangat cepat. */
    public static int paceZone(double paceSecPerKm) {
        if (paceSecPerKm <= 0) return 0;
        if (paceSecPerKm >= 420) return 1; // >= 7'00"/km
        if (paceSecPerKm >= 360) return 2; // 6'00"–7'00"
        if (paceSecPerKm >= 300) return 3; // 5'00"–6'00"
        return 4;
    }

    public static String paceZoneName(int zone) {
        switch (zone) {
            case 1:
                return "Santai";
            case 2:
                return "Sedang";
            case 3:
                return "Cepat";
            case 4:
                return "Sangat cepat";
            default:
                return "-";
        }
    }
}
