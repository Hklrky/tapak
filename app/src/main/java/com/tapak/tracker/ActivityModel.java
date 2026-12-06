package com.tapak.tracker;

import java.util.ArrayList;
import java.util.List;

/**
 * Model satu aktivitas. Field baru (note, photoUri, splits, elevationGainM,
 * avgSpeedKmh) dibuat nullable / default 0 agar JSON lama (v1.3) tetap bisa
 * dibaca Gson tanpa crash — ini perbaikan bug kompatibilitas penyimpanan.
 */
public class ActivityModel {
    public String id;
    public String title;
    public String sportType;
    public String date;
    public long timestampMs;
    public double distanceKm;
    public String durationStr;
    public String paceStr;
    public int calories;
    public int kudosCount;
    public List<RoutePoint> routePoints;

    // --- Field baru v2.0 (boleh null/0 pada data lama) ---
    public String note;                 // catatan per aktivitas
    public String photoUri;             // URI foto aktivitas (String, bukan Uri, agar Gson aman)
    public List<Double> splitsSeconds;  // detik per km (split per km)
    public double elevationGainM;       // total elevasi naik (meter)
    public double avgSpeedKmh;          // kecepatan rata-rata

    // --- Field baru v2.2.0 (boleh null/0 pada data lama) ---
    public int maxHr;                   // detak jantung maks sesi (bpm, 0 = tanpa sensor)
    public int avgHr;                   // detak jantung rata-rata sesi (bpm)
    public int steps;                   // jumlah langkah selama sesi
    public List<Double> lapSeconds;     // detik per lap (manual + auto-lap)
    public List<SportSegment> segments; // segmen triathlon: olahraga + detik

    public static class SportSegment {
        public String sport;
        public long seconds;

        public SportSegment(String sport, long seconds) {
            this.sport = sport;
            this.seconds = seconds;
        }
    }

    public static class RoutePoint {
        public double lat;
        public double lon;
        public double ele; // elevasi, default 0 pada data lama

        public RoutePoint(double lat, double lon) {
            this(lat, lon, 0.0);
        }

        public RoutePoint(double lat, double lon, double ele) {
            this.lat = lat;
            this.lon = lon;
            this.ele = ele;
        }
    }

    public ActivityModel(String id, String title, String sportType, String date, long timestampMs,
                         double distanceKm, String durationStr, String paceStr, int calories,
                         List<RoutePoint> routePoints) {
        this.id = id;
        this.title = title;
        this.sportType = sportType;
        this.date = date;
        this.timestampMs = timestampMs;
        this.distanceKm = distanceKm;
        this.durationStr = durationStr;
        this.paceStr = paceStr;
        this.calories = calories;
        this.kudosCount = 0;
        this.routePoints = routePoints != null ? routePoints : new ArrayList<>();
        this.note = "";
        this.photoUri = "";
        this.splitsSeconds = new ArrayList<>();
        this.elevationGainM = 0.0;
        this.avgSpeedKmh = 0.0;
        this.maxHr = 0;
        this.avgHr = 0;
        this.steps = 0;
        this.lapSeconds = new ArrayList<>();
        this.segments = new ArrayList<>();
    }

    /** Aman dipanggil pada data lama: kembalikan list kosong bila null. */
    public List<RoutePoint> safeRoutePoints() {
        return routePoints != null ? routePoints : new ArrayList<>();
    }

    public List<Double> safeSplits() {
        return splitsSeconds != null ? splitsSeconds : new ArrayList<>();
    }

    public String safeNote() {
        return note != null ? note : "";
    }

    public List<Double> safeLapSeconds() {
        return lapSeconds != null ? lapSeconds : new ArrayList<>();
    }

    public List<SportSegment> safeSegments() {
        return segments != null ? segments : new ArrayList<>();
    }

    public boolean hasPhoto() {
        return photoUri != null && !photoUri.isEmpty();
    }

    /** Durasi dalam detik, diparse dari durationStr "HH:MM:SS" (tahan terhadap format rusak). */
    public long durationSeconds() {
        if (durationStr == null) return 0;
        try {
            String[] p = durationStr.split(":");
            if (p.length == 3) {
                return Long.parseLong(p[0]) * 3600 + Long.parseLong(p[1]) * 60 + Long.parseLong(p[2]);
            }
            if (p.length == 2) return Long.parseLong(p[0]) * 60 + Long.parseLong(p[1]);
        } catch (Exception ignored) {
        }
        return 0;
    }
}
