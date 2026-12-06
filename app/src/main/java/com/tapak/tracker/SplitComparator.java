package com.tapak.tracker;

import java.util.List;
import java.util.Locale;

/**
 * v2.2.0 (fitur 26) — Perbandingan split antar sesi: bandingkan
 * split per km dua aktivitas (olahraga yang sama), km demi km —
 * mana yang lebih cepat di tiap kilometer. Ditampilkan di dialog
 * detail aktivitas ("Bandingkan Split").
 */
public final class SplitComparator {

    private SplitComparator() {
    }

    /** Teks perbandingan split dua aktivitas. */
    public static String compareText(ActivityModel a, ActivityModel b) {
        if (a == null || b == null) return "Pilih dua aktivitas untuk dibandingkan.";
        List<Double> sa = a.safeSplits();
        List<Double> sb = b.safeSplits();
        if (sa.isEmpty() || sb.isEmpty()) {
            return "Salah satu aktivitas belum punya data split per km.";
        }
        StringBuilder out = new StringBuilder();
        out.append("Bandingkan Split\n");
        out.append(a.title).append(" vs ").append(b.title).append("\n\n");
        int n = Math.min(sa.size(), sb.size());
        int winA = 0, winB = 0;
        for (int i = 0; i < n; i++) {
            double ta = sa.get(i), tb = sb.get(i);
            String faster = ta < tb ? "◀ " + a.title : (tb < ta ? b.title + " ▶" : "Seri");
            if (ta < tb) winA++;
            else if (tb < ta) winB++;
            out.append(String.format(Locale.US, "Km %d: %s vs %s — %s\n",
                    i + 1, fmtSplit(ta), fmtSplit(tb), faster));
        }
        out.append("\nKesimpulan: ").append(a.title).append(" menang ").append(winA)
                .append(" km, ").append(b.title).append(" menang ").append(winB).append(" km.");
        return out.toString();
    }

    private static String fmtSplit(double seconds) {
        long s = Math.round(seconds);
        return String.format(Locale.US, "%d'%02d\"", s / 60, s % 60);
    }

    /** Aktivitas sebelumnya di olahraga yang sama (untuk dibandingkan). */
    public static ActivityModel previousSameSport(ActivityModel current, List<ActivityModel> list) {
        if (current == null || list == null) return null;
        for (ActivityModel a : list) {
            if (a != null && a != current && current.sportType != null
                    && current.sportType.equals(a.sportType)) {
                return a;
            }
        }
        return null;
    }
}
