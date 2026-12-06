package com.tapak.tracker;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Pencapaian / badge + streak harian. Badge disimpan di SharedPreferences
 * terpisah agar tidak hilang saat riwayat dihapus.
 */
public class Achievements {

    public static class Badge {
        public final String id, title, desc;

        public Badge(String id, String title, String desc) {
            this.id = id;
            this.title = title;
            this.desc = desc;
        }
    }

    private static final String PREFS = "TAPAK_BADGES";
    private final SharedPreferences prefs;

    public Achievements(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public List<Badge> allBadges() {
        List<Badge> out = new ArrayList<>();
        out.add(new Badge("first", "Langkah Pertama", "Selesaikan aktivitas pertamamu"));
        out.add(new Badge("run5k", "5K Finisher", "Selesaikan 5 km dalam satu aktivitas"));
        out.add(new Badge("run10k", "10K Finisher", "Selesaikan 10 km dalam satu aktivitas"));
        out.add(new Badge("streak3", "Konsisten 3 Hari", "Olahraga 3 hari berturut-turut"));
        out.add(new Badge("streak7", "Seminggu Penuh", "Olahraga 7 hari berturut-turut"));
        out.add(new Badge("total100", "100 KM Club", "Total jarak mencapai 100 km"));
        out.add(new Badge("total500", "500 KM Club", "Total jarak mencapai 500 km"));
        // v2.2.0: badge baru — half/full marathon, triathlon, streak 30 hari, 1000 km.
        out.add(new Badge("half21", "Half Marathon", "Selesaikan 21,1 km dalam satu aktivitas"));
        out.add(new Badge("full42", "Marathon", "Selesaikan 42,2 km dalam satu aktivitas"));
        out.add(new Badge("triathlete", "Triatlet", "Selesaikan satu sesi triathlon (multi-olahraga)"));
        out.add(new Badge("streak30", "Sebulan Konsisten", "Olahraga 30 hari berturut-turut"));
        out.add(new Badge("total1000", "1000 KM Club", "Total jarak mencapai 1000 km"));
        return out;
    }

    public boolean has(String id) {
        return prefs.getBoolean("badge_" + id, false);
    }

    public List<Badge> earned() {
        List<Badge> out = new ArrayList<>();
        for (Badge b : allBadges()) if (has(b.id)) out.add(b);
        return out;
    }

    /**
     * Cek badge baru setelah satu aktivitas tersimpan. Kembalikan badge yang
     * BARU didapat (kosong bila tidak ada) agar UI bisa memberi selamat.
     */
    public List<Badge> checkNew(ActivityModel latest, List<ActivityModel> all) {
        List<Badge> fresh = new ArrayList<>();
        if (latest == null || all == null) return fresh;
        double totalKm = 0;
        for (ActivityModel a : all) if (a != null) totalKm += a.distanceKm;
        int streak = StatsCalculator.dailyStreak(all);

        unlock(fresh, "first", all.size() >= 1);
        unlock(fresh, "run5k", latest.distanceKm >= 5);
        unlock(fresh, "run10k", latest.distanceKm >= 10);
        unlock(fresh, "streak3", streak >= 3);
        unlock(fresh, "streak7", streak >= 7);
        unlock(fresh, "total100", totalKm >= 100);
        unlock(fresh, "total500", totalKm >= 500);
        unlock(fresh, "half21", latest.distanceKm >= 21.1);
        unlock(fresh, "full42", latest.distanceKm >= 42.2);
        unlock(fresh, "triathlete", "Triathlon".equals(latest.sportType));
        unlock(fresh, "streak30", streak >= 30);
        unlock(fresh, "total1000", totalKm >= 1000);
        return fresh;
    }

    private void unlock(List<Badge> fresh, String id, boolean condition) {
        if (condition && !has(id)) {
            prefs.edit().putBoolean("badge_" + id, true).apply();
            for (Badge b : allBadges()) {
                if (b.id.equals(id)) {
                    fresh.add(b);
                    break;
                }
            }
        }
    }
}
