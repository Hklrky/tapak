package com.tapak.tracker;

import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.2.0 (fitur 6) — Ikuti rute GPX: muat rute dari file GPX yang
 * diimpor, gambar di peta, hitung jarak ke titik rute terdekat, beri
 * peringatan bila keluar rute (> 50 m), dan laporkan progres mengikuti
 * rute. Dipakai saat merekam dengan rute aktif.
 */
public class RouteFollower {

    public interface RouteListener {
        void onOffRoute(double distanceM);
        void onBackOnRoute();
        void onRouteFinished();
    }

    public static final double OFF_ROUTE_M = 50.0;

    private final List<GeoPoint> route = new ArrayList<>();
    private RouteListener listener;
    private boolean active = false;
    private boolean offRoute = false;
    private int nearestIndex = 0;
    private double nearestDistanceM = 0;

    public void setListener(RouteListener l) {
        this.listener = l;
    }

    public void setRoute(List<ActivityModel.RoutePoint> points) {
        route.clear();
        if (points != null) {
            for (ActivityModel.RoutePoint p : points) {
                route.add(new GeoPoint(p.lat, p.lon));
            }
        }
        active = !route.isEmpty();
        offRoute = false;
        nearestIndex = 0;
    }

    public boolean isActive() {
        return active;
    }

    public void stop() {
        active = false;
        offRoute = false;
    }

    public List<GeoPoint> getRoute() {
        return new ArrayList<>(route);
    }

    /** Progres mengikuti rute 0..100%. */
    public int progressPercent() {
        if (route.isEmpty()) return 0;
        return (int) Math.round((nearestIndex * 100.0) / Math.max(1, route.size() - 1));
    }

    public double nearestDistanceM() {
        return nearestDistanceM;
    }

    /** Dipanggil tiap ada lokasi GPS baru saat merekam. */
    public void onLocation(double lat, double lon) {
        if (!active || route.isEmpty()) return;
        double best = Double.MAX_VALUE;
        int bestIdx = nearestIndex;
        // Cari titik terdekat mulai dari indeks terakhir (rute dilalui berurutan).
        int from = Math.max(0, nearestIndex - 5);
        int to = Math.min(route.size(), nearestIndex + 40);
        for (int i = from; i < to; i++) {
            double d = haversineM(lat, lon, route.get(i).getLatitude(), route.get(i).getLongitude());
            if (d < best) {
                best = d;
                bestIdx = i;
            }
        }
        nearestIndex = bestIdx;
        nearestDistanceM = best;
        if (best > OFF_ROUTE_M && !offRoute) {
            offRoute = true;
            if (listener != null) listener.onOffRoute(best);
        } else if (best <= OFF_ROUTE_M && offRoute) {
            offRoute = false;
            if (listener != null) listener.onBackOnRoute();
        }
        if (nearestIndex >= route.size() - 2 && listener != null) {
            listener.onRouteFinished();
            active = false;
        }
    }

    public static double haversineM(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }
}
