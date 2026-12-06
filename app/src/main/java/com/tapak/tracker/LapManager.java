package com.tapak.tracker;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.2.0 (fitur 33) — Lap manual + auto-lap per km: pengguna bisa
 * menekan tombol LAP kapan saja saat merekam; tiap 1 km juga otomatis
 * tercatat sebagai lap. Daftar lap (waktu + jarak) tersimpan bersama
 * aktivitas dan ditampilkan di detail.
 */
public class LapManager {

    public static class Lap {
        public final int number;
        public final double distanceKm;
        public final long seconds;

        public Lap(int number, double distanceKm, long seconds) {
            this.number = number;
            this.distanceKm = distanceKm;
            this.seconds = seconds;
        }
    }

    private final List<Lap> laps = new ArrayList<>();
    private double lastLapKm = 0;
    private long lastLapElapsedSec = 0;

    public void reset() {
        laps.clear();
        lastLapKm = 0;
        lastLapElapsedSec = 0;
    }

    /** Lap manual dari tombol LAP. Kembalikan null bila jarak belum berubah. */
    public Lap manualLap(double totalKm, long elapsedSec) {
        if (totalKm - lastLapKm < 0.05) return null;
        Lap lap = new Lap(laps.size() + 1, totalKm - lastLapKm, elapsedSec - lastLapElapsedSec);
        laps.add(lap);
        lastLapKm = totalKm;
        lastLapElapsedSec = elapsedSec;
        return lap;
    }

    /** Auto-lap tiap 1 km penuh. Kembalikan lap baru, atau null. */
    public Lap autoLap(double totalKm, long elapsedSec) {
        int wholeKm = (int) totalKm;
        if (wholeKm < 1 || wholeKm <= (int) lastLapKm) return null;
        // Hanya catat bila lap terakhir belum mencakup km ini.
        if (lastLapKm >= wholeKm) return null;
        Lap lap = new Lap(laps.size() + 1, wholeKm - lastLapKm, elapsedSec - lastLapElapsedSec);
        laps.add(lap);
        lastLapKm = wholeKm;
        lastLapElapsedSec = elapsedSec;
        return lap;
    }

    public List<Lap> getLaps() {
        return new ArrayList<>(laps);
    }

    /** Detik per lap, untuk disimpan di ActivityModel.lapSeconds. */
    public List<Double> lapSecondsList() {
        List<Double> out = new ArrayList<>();
        for (Lap l : laps) out.add((double) l.seconds);
        return out;
    }

    public String summaryText() {
        if (laps.isEmpty()) return "Belum ada lap.";
        StringBuilder sb = new StringBuilder("Lap:\n");
        for (Lap l : laps) {
            sb.append("• Lap ").append(l.number).append(": ")
                    .append(String.format(java.util.Locale.US, "%.2f km", l.distanceKm))
                    .append(" — ").append(StatsCalculator.formatDuration(l.seconds)).append("\n");
        }
        return sb.toString().trim();
    }
}
