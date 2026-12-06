package com.tapak.tracker;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * v2.2.0 (fitur 22) — Tantangan mingguan + papan peringkat lokal:
 * target jarak minggu ini (default 20 km) dengan progres pengguna,
 * dan peringkat pengguna vs teman (data lokal dari FriendManager).
 * Semua dihitung lokal — tanpa server.
 */
public final class ChallengeManager {

    private ChallengeManager() {
    }

    public static class RankEntry {
        public final String name;
        public final double weeklyKm;
        public final boolean isYou;

        public RankEntry(String name, double weeklyKm, boolean isYou) {
            this.name = name;
            this.weeklyKm = weeklyKm;
            this.isYou = isYou;
        }
    }

    /** Papan peringkat minggu ini, terurut dari yang terjauh. */
    public static List<RankEntry> leaderboard(List<ActivityModel> myActivities,
                                              List<FriendManager.Friend> friends, String myName) {
        List<RankEntry> out = new ArrayList<>();
        double myKm = StatsCalculator.weeklyTotalKm(myActivities);
        out.add(new RankEntry(myName != null && !myName.isEmpty() ? myName : "Kamu", myKm, true));
        if (friends != null) {
            for (FriendManager.Friend f : friends) {
                out.add(new RankEntry(f.name, f.weeklyKm, false));
            }
        }
        out.sort((a, b) -> Double.compare(b.weeklyKm, a.weeklyKm));
        return out;
    }

    public static String challengeText(List<ActivityModel> myActivities, double targetKm) {
        double done = StatsCalculator.weeklyTotalKm(myActivities);
        int pct = targetKm > 0 ? (int) Math.round((done / targetKm) * 100) : 0;
        if (done >= targetKm) {
            return String.format(Locale.US,
                    "🏆 Tantangan minggu ini SELESAI! %.2f / %.0f km (100%%).",
                    done, targetKm);
        }
        return String.format(Locale.US,
                "🎯 Tantangan minggu ini: %.2f / %.0f km (%d%%). Sisa %.2f km lagi!",
                done, targetKm, Math.min(pct, 100), Math.max(0, targetKm - done));
    }

    public static String leaderboardText(List<RankEntry> board) {
        StringBuilder sb = new StringBuilder("Papan Peringkat Minggu Ini:\n");
        for (int i = 0; i < board.size(); i++) {
            RankEntry e = board.get(i);
            sb.append(i + 1).append(". ").append(e.name)
                    .append(" — ").append(String.format(Locale.US, "%.2f km", e.weeklyKm));
            if (e.isYou) sb.append(" (Kamu)");
            sb.append("\n");
        }
        return sb.toString().trim();
    }
}
