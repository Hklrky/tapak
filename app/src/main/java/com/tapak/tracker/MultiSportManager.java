package com.tapak.tracker;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.2.0 (fitur 10) — Mode triathlon / multi-olahraga: satu sesi
 * perekaman bisa berganti olahraga (Lari → Gowes → Jalan) tanpa
 * berhenti. Tiap segmen dicatat waktunya (termasuk transisi), dan
 * aktivitas tersimpan bertipe "Triathlon" dengan rincian segmen.
 */
public class MultiSportManager {

    public static class Segment {
        public final String sport;
        public final long seconds;

        public Segment(String sport, long seconds) {
            this.sport = sport;
            this.seconds = seconds;
        }
    }

    private final List<Segment> segments = new ArrayList<>();
    private String currentSport = "Lari";
    private long segmentStartElapsedSec = 0;
    private boolean active = false;

    public void start(String firstSport, long elapsedSec) {
        segments.clear();
        currentSport = firstSport;
        segmentStartElapsedSec = elapsedSec;
        active = true;
    }

    public void stop() {
        active = false;
    }

    public boolean isActive() {
        return active;
    }

    public String getCurrentSport() {
        return currentSport;
    }

    /** Ganti olahraga di tengah sesi; segmen lama ditutup. */
    public void switchSport(String newSport, long elapsedSec) {
        if (!active || newSport == null || newSport.equals(currentSport)) return;
        segments.add(new Segment(currentSport, elapsedSec - segmentStartElapsedSec));
        currentSport = newSport;
        segmentStartElapsedSec = elapsedSec;
    }

    /** Tutup sesi: kembalikan semua segmen termasuk yang sedang berjalan. */
    public List<Segment> finish(long elapsedSec) {
        if (active) {
            segments.add(new Segment(currentSport, elapsedSec - segmentStartElapsedSec));
            active = false;
        }
        return new ArrayList<>(segments);
    }

    public String summaryText() {
        if (segments.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("Segmen triathlon:\n");
        for (Segment s : segments) {
            sb.append("• ").append(s.sport).append(": ")
                    .append(StatsCalculator.formatDuration(s.seconds)).append("\n");
        }
        return sb.toString().trim();
    }
}
