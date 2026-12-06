package com.tapak.tracker;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.2.0 (fitur 5) — Rencana latihan mingguan: dibuat dari target lomba
 * (5K / 10K / Half Marathon) + volume mingguan terakhir pengguna.
 * Murni perhitungan lokal, tanpa server.
 */
public final class TrainingPlan {

    private TrainingPlan() {
    }

    public static class PlanDay {
        public final String day;
        public final String type;
        public final double distanceKm;
        public final String desc;

        public PlanDay(String day, String type, double distanceKm, String desc) {
            this.day = day;
            this.type = type;
            this.distanceKm = distanceKm;
            this.desc = desc;
        }
    }

    public static final String[] GOALS = {"5K", "10K", "Half Marathon (21K)"};

    /** Bangun rencana 7 hari. weeklyKm = total km minggu lalu (0 bila baru). */
    public static List<PlanDay> buildPlan(String goal, double weeklyKm) {
        List<PlanDay> out = new ArrayList<>();
        double base = weeklyKm > 0 ? weeklyKm : 10.0;
        double longRun, tempo, easy, intervalKm;
        if (goal.contains("21K")) {
            longRun = base * 0.45;
            tempo = base * 0.20;
            easy = base * 0.12;
            intervalKm = 6.0;
        } else if (goal.contains("10K")) {
            longRun = base * 0.40;
            tempo = base * 0.18;
            easy = base * 0.10;
            intervalKm = 4.0;
        } else {
            longRun = base * 0.35;
            tempo = base * 0.15;
            easy = base * 0.08;
            intervalKm = 3.0;
        }
        out.add(new PlanDay("Senin", "Istirahat", 0, "Pemulihan penuh. Peregangan ringan 10 menit."));
        out.add(new PlanDay("Selasa", "Interval", intervalKm,
                "Pemanasan 1 km, lalu interval kerja/istirahat, pendinginan 1 km."));
        out.add(new PlanDay("Rabu", "Lari santai", easy, "Pace santai, masih bisa ngobrol."));
        out.add(new PlanDay("Kamis", "Tempo", tempo, "Pace tempo — cepat tapi masih terkendali."));
        out.add(new PlanDay("Jumat", "Istirahat", 0, "Istirahat atau jalan santai 30 menit."));
        out.add(new PlanDay("Sabtu", "Lari santai", easy, "Pace santai + 6x sprint 100 m di akhir."));
        out.add(new PlanDay("Minggu", "Long run", longRun,
                "Lari jauh pelan — fondasi utama untuk target " + goal + "."));
        return out;
    }

    public static double totalKm(List<PlanDay> plan) {
        double t = 0;
        if (plan == null) return 0;
        for (PlanDay d : plan) t += d.distanceKm;
        return t;
    }
}
