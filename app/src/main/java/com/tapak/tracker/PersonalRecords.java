package com.tapak.tracker;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * v2.2.0 (fitur 19) — Rekor pribadi per jarak (1K / 5K / 10K / 21K /
 * 42K): waktu tercepat yang pernah dicapai, dihitung dari aktivitas
 * yang jaraknya mencapai target (pace rata-rata x target) dan dari
 * split per km tercepat untuk 1K. Jujur: hanya jarak yang benar-benar
 * pernah ditempuh yang dihitung.
 */
public final class PersonalRecords {

    private PersonalRecords() {
    }

    public static final double[] DISTANCES_KM = {1.0, 5.0, 10.0, 21.1, 42.2};
    public static final String[] DISTANCE_LABELS = {"1K", "5K", "10K", "Half Marathon", "Marathon"};

    /** label -> detik tercepat, atau -1 bila belum pernah mencapai jarak itu. */
    public static Map<String, Long> bestTimes(List<ActivityModel> list) {
        Map<String, Long> out = new LinkedHashMap<>();
        for (int i = 0; i < DISTANCES_KM.length; i++) {
            out.put(DISTANCE_LABELS[i], bestTimeFor(list, DISTANCES_KM[i]));
        }
        return out;
    }

    private static long bestTimeFor(List<ActivityModel> list, double targetKm) {
        if (list == null) return -1;
        long best = -1;
        for (ActivityModel a : list) {
            if (a == null || a.distanceKm < targetKm - 0.01 || a.durationSeconds() <= 0) continue;
            // Estimasi waktu untuk target dari pace rata-rata aktivitas itu.
            long est = Math.round((a.durationSeconds() / a.distanceKm) * targetKm);
            if (best < 0 || est < best) best = est;
        }
        return best;
    }

    /** Split 1 km tercepat sepanjang riwayat (detik). */
    public static long fastestKmSplit(List<ActivityModel> list) {
        long best = -1;
        if (list == null) return -1;
        for (ActivityModel a : list) {
            if (a == null) continue;
            for (double s : a.safeSplits()) {
                if (s > 0 && (best < 0 || s < best)) best = Math.round(s);
            }
        }
        return best;
    }

    public static String formatRecord(long seconds) {
        if (seconds < 0) return "Belum ada";
        return StatsCalculator.formatDuration(seconds);
    }

    public static String summaryText(List<ActivityModel> list) {
        StringBuilder sb = new StringBuilder("Rekor Pribadi:\n");
        Map<String, Long> map = bestTimes(list);
        for (Map.Entry<String, Long> e : map.entrySet()) {
            sb.append("• ").append(e.getKey()).append(": ")
                    .append(formatRecord(e.getValue())).append("\n");
        }
        long fastKm = fastestKmSplit(list);
        sb.append("• Split 1 km tercepat: ")
                .append(fastKm < 0 ? "Belum ada"
                        : String.format(Locale.US, "%d'%02d\"",
                        fastKm / 60, fastKm % 60));
        return sb.toString();
    }
}
