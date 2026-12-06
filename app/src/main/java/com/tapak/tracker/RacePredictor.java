package com.tapak.tracker;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v2.2.0 (fitur 20) — Prediksi waktu lomba (Riegel): dari aktivitas
 * terbaik terakhir (jarak terpanjang), prediksi waktu 5K / 10K /
 * Half Marathon / Marathon dengan rumus T2 = T1 x (D2/D1)^1.06.
 * Ditampilkan di dialog Profil; jelas diberi label "prediksi".
 */
public final class RacePredictor {

    private RacePredictor() {
    }

    public static final double[] TARGETS_KM = {5.0, 10.0, 21.1, 42.2};
    public static final String[] TARGET_LABELS = {"5K", "10K", "Half Marathon", "Marathon"};

    /** Prediksi (detik) per target; kosong bila belum ada aktivitas. */
    public static Map<String, Long> predict(List<ActivityModel> list) {
        Map<String, Long> out = new LinkedHashMap<>();
        ActivityModel ref = bestReference(list);
        if (ref == null) return out;
        double d1 = ref.distanceKm;
        double t1 = ref.durationSeconds();
        for (int i = 0; i < TARGETS_KM.length; i++) {
            double d2 = TARGETS_KM[i];
            long t2 = Math.round(t1 * Math.pow(d2 / d1, 1.06));
            out.put(TARGET_LABELS[i], t2);
        }
        return out;
    }

    /** Referensi: aktivitas lari terpanjang (paling stabil untuk prediksi). */
    private static ActivityModel bestReference(List<ActivityModel> list) {
        if (list == null) return null;
        ActivityModel best = null;
        for (ActivityModel a : list) {
            if (a == null || a.durationSeconds() <= 0 || a.distanceKm < 1.0) continue;
            if (!"Lari".equals(a.sportType)) continue;
            if (best == null || a.distanceKm > best.distanceKm) best = a;
        }
        if (best == null) {
            for (ActivityModel a : list) {
                if (a != null && a.durationSeconds() > 0 && a.distanceKm >= 1.0) {
                    if (best == null || a.distanceKm > best.distanceKm) best = a;
                }
            }
        }
        return best;
    }

    public static String summaryText(List<ActivityModel> list) {
        Map<String, Long> map = predict(list);
        if (map.isEmpty()) {
            return "Prediksi lomba: selesaikan dulu minimal 1 aktivitas lari ≥ 1 km.";
        }
        StringBuilder sb = new StringBuilder("Prediksi waktu lomba (Riegel):\n");
        for (Map.Entry<String, Long> e : map.entrySet()) {
            sb.append("• ").append(e.getKey()).append(": ")
                    .append(StatsCalculator.formatDuration(e.getValue())).append("\n");
        }
        return sb.toString().trim();
    }
}
