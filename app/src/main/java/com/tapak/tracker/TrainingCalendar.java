package com.tapak.tracker;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * v2.2.0 (fitur 27) — Kalender latihan: ringkasan bulan ini — hari
 * apa saja ada aktivitas, total km per minggu dalam bulan, dan hari
 * tersibuk. Dipakai untuk dialog kalender di Pengaturan/Profil.
 */
public final class TrainingCalendar {

    private TrainingCalendar() {
    }

    public static class MonthSummary {
        public final int year;
        public final int month; // 1..12
        public final Set<Integer> activeDays = new HashSet<>();
        public final List<Double> weeklyKm = new ArrayList<>();
        public double totalKm = 0;
        public int activeDayCount = 0;

        public MonthSummary(int year, int month) {
            this.year = year;
            this.month = month;
        }
    }

    public static MonthSummary summarize(List<ActivityModel> list, int year, int month) {
        MonthSummary out = new MonthSummary(year, month);
        if (list == null) return out;
        Calendar cal = Calendar.getInstance();
        for (ActivityModel a : list) {
            if (a == null || a.timestampMs <= 0) continue;
            cal.setTimeInMillis(a.timestampMs);
            int y = cal.get(Calendar.YEAR);
            int m = cal.get(Calendar.MONTH) + 1;
            if (y != year || m != month) continue;
            out.activeDays.add(cal.get(Calendar.DAY_OF_MONTH));
            out.totalKm += a.distanceKm;
            int week = cal.get(Calendar.WEEK_OF_MONTH);
            while (out.weeklyKm.size() < week) out.weeklyKm.add(0.0);
            out.weeklyKm.set(week - 1, out.weeklyKm.get(week - 1) + a.distanceKm);
        }
        out.activeDayCount = out.activeDays.size();
        return out;
    }

    /** Kalender teks bulan ini: "●" untuk hari aktif. */
    public static String monthText(List<ActivityModel> list) {
        Calendar now = Calendar.getInstance();
        int year = now.get(Calendar.YEAR);
        int month = now.get(Calendar.MONTH) + 1;
        MonthSummary s = summarize(list, year, month);
        String monthName = new java.text.SimpleDateFormat("MMMM yyyy", new Locale("id", "ID"))
                .format(now.getTime());
        StringBuilder sb = new StringBuilder("Kalender latihan — ").append(monthName).append("\n");
        sb.append("Hari aktif: ").append(s.activeDayCount).append(" hari • Total: ")
                .append(String.format(Locale.US, "%.2f km", s.totalKm)).append("\n");
        Calendar first = Calendar.getInstance();
        first.set(year, month - 1, 1);
        int daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        int startDow = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7; // Senin = 0
        sb.append("Sn Sl Rb Km Jm Sb Mg\n");
        for (int i = 0; i < startDow; i++) sb.append("   ");
        for (int d = 1; d <= daysInMonth; d++) {
            boolean active = s.activeDays.contains(d);
            sb.append(String.format(Locale.US, "%2d%s", d, active ? "●" : " "));
            if ((d + startDow) % 7 == 0) sb.append("\n");
            else sb.append(" ");
        }
        return sb.toString().trim();
    }
}
