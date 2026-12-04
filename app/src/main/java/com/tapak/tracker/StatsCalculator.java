package com.tapak.tracker;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Semua perhitungan statistik di satu tempat yang bisa diuji — sebelumnya
 * tersebar di MainActivity dan ada bug: "total mingguan" menjumlah SEMUA
 * riwayat, bukan minggu ini saja.
 */
public final class StatsCalculator {

    private StatsCalculator() {
    }

    public static String formatDuration(long seconds) {
        long h = seconds / 3600, m = (seconds % 3600) / 60, s = seconds % 60;
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s);
    }

    /** Pace "M'SS\"" per km; kembalikan "0'00\"" bila jarak/durasi tidak valid. */
    public static String formatPace(long seconds, double km) {
        if (km < 0.005 || seconds <= 0) return "0'00\"";
        double pace = (seconds / 60.0) / km;
        int min = (int) pace;
        int sec = (int) Math.round((pace - min) * 60);
        if (sec == 60) {
            min++;
            sec = 0;
        }
        return String.format(Locale.US, "%d'%02d\"", min, sec);
    }

    /**
     * Kalori = MET x berat(kg) x durasi(jam). MET: Lari 9.8, Gowes 7.5, Jalan 3.8.
     * Fallback ke rumus lama (per-km) bila berat tidak masuk akal.
     */
    public static int calculateCalories(String sport, double km, long seconds, float weightKg) {
        if (weightKg > 20 && weightKg < 300 && seconds > 0) {
            double met = "Gowes".equals(sport) ? 7.5 : ("Jalan".equals(sport) ? 3.8 : 9.8);
            return (int) Math.round(met * weightKg * (seconds / 3600.0));
        }
        if ("Gowes".equals(sport)) return (int) (km * 32);
        if ("Jalan".equals(sport)) return (int) (km * 45);
        return (int) (km * 65);
    }

    public static double avgSpeedKmh(double km, long seconds) {
        if (seconds <= 0) return 0;
        return km / (seconds / 3600.0);
    }

    /** Estimasi waktu selesai untuk target jarak (detik), -1 bila pace belum ada. */
    public static long estimateFinishSeconds(double targetKm, double currentKm, long elapsedSec) {
        if (currentKm < 0.05 || elapsedSec <= 0) return -1;
        double remainingKm = targetKm - currentKm;
        if (remainingKm <= 0) return 0;
        return Math.round((elapsedSec / currentKm) * remainingKm);
    }

    /** Kunci minggu (tahun-minggu, Senin sebagai hari pertama). */
    public static String weekKey(long timeMs) {
        Calendar c = Calendar.getInstance();
        c.setFirstDayOfWeek(Calendar.MONDAY);
        c.setMinimalDaysInFirstWeek(4); // ISO-8601: minggu 1 punya >=4 hari
        c.setTimeInMillis(timeMs);
        return c.get(Calendar.YEAR) + "-W" + c.get(Calendar.WEEK_OF_YEAR);
    }

    public static String monthKey(long timeMs) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(timeMs);
        return c.get(Calendar.YEAR) + "-" + (c.get(Calendar.MONTH) + 1);
    }

    public static String dayKey(long timeMs) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(timeMs);
        return c.get(Calendar.YEAR) + "-" + (c.get(Calendar.MONTH) + 1) + "-" + c.get(Calendar.DAY_OF_MONTH);
    }

    /** Total km minggu ini SAJA (bug lama: menjumlah semua riwayat). */
    public static double weeklyTotalKm(List<ActivityModel> list) {
        return totalKmForWeek(list, System.currentTimeMillis());
    }

    public static double totalKmForWeek(List<ActivityModel> list, long nowMs) {
        String key = weekKey(nowMs);
        double total = 0;
        if (list == null) return 0;
        for (ActivityModel a : list) {
            if (a != null && key.equals(weekKey(a.timestampMs > 0 ? a.timestampMs : nowMs))) {
                total += a.distanceKm;
            }
        }
        return total;
    }

    public static double monthlyTotalKm(List<ActivityModel> list) {
        String key = monthKey(System.currentTimeMillis());
        double total = 0;
        if (list == null) return 0;
        for (ActivityModel a : list) {
            if (a != null && key.equals(monthKey(a.timestampMs > 0 ? a.timestampMs : System.currentTimeMillis()))) {
                total += a.distanceKm;
            }
        }
        return total;
    }

    public static double todayTotalKm(List<ActivityModel> list) {
        String key = dayKey(System.currentTimeMillis());
        double total = 0;
        if (list == null) return 0;
        for (ActivityModel a : list) {
            if (a != null && key.equals(dayKey(a.timestampMs))) total += a.distanceKm;
        }
        return total;
    }

    /** Streak HARIAN (bug lama: streak mingguan yang dilabeli streak). */
    public static int dailyStreak(List<ActivityModel> list) {
        if (list == null || list.isEmpty()) return 0;
        java.util.Set<String> days = new java.util.HashSet<>();
        for (ActivityModel a : list) {
            if (a != null && a.timestampMs > 0) days.add(dayKey(a.timestampMs));
        }
        Calendar cursor = Calendar.getInstance();
        // Hari ini belum ada aktivitas masih boleh dihitung dari kemarin.
        if (!days.contains(dayKey(cursor.getTimeInMillis()))) {
            cursor.add(Calendar.DAY_OF_YEAR, -1);
            if (!days.contains(dayKey(cursor.getTimeInMillis()))) return 0;
        }
        int streak = 0;
        while (days.contains(dayKey(cursor.getTimeInMillis()))) {
            streak++;
            cursor.add(Calendar.DAY_OF_YEAR, -1);
        }
        return streak;
    }

    /** Rata-rata pace per km dari daftar split (detik). */
    public static List<String> formatSplits(List<Double> splitsSeconds) {
        List<String> out = new ArrayList<>();
        if (splitsSeconds == null) return out;
        for (int i = 0; i < splitsSeconds.size(); i++) {
            long s = Math.round(splitsSeconds.get(i));
            out.add("Km " + (i + 1) + ": " + formatDuration(s));
        }
        return out;
    }

    /** Perbandingan dengan aktivitas sebelumnya di olahraga yang sama. */
    public static String compareWithPrevious(ActivityModel current, List<ActivityModel> list) {
        if (current == null || list == null) return "";
        ActivityModel prev = null;
        for (ActivityModel a : list) {
            if (a != null && a != current && current.sportType != null
                    && current.sportType.equals(a.sportType)) {
                prev = a; // list terurut terbaru dulu
                break;
            }
        }
        if (prev == null) return "Aktivitas pertama untuk " + current.sportType + ".";
        double dKm = current.distanceKm - prev.distanceKm;
        long dSec = current.durationSeconds() - prev.durationSeconds();
        String paceNote = current.paceStr != null && current.paceStr.equals(prev.paceStr)
                ? "pace sama" : "pace " + current.paceStr + " vs " + prev.paceStr;
        return String.format(Locale.US,
                "vs %s sebelumnya: jarak %s%.2f km, durasi %s%d dtk, %s.",
                prev.title != null ? prev.title : "aktivitas",
                dKm >= 0 ? "+" : "", dKm, dSec >= 0 ? "+" : "", dSec, paceNote);
    }
}
