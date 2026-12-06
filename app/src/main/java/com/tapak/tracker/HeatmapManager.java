package com.tapak.tracker;

import android.graphics.Color;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.2.0 (fitur 24) — Peta panas rute: menggambar SEMUA rute riwayat
 * di peta utama dengan garis tipis transparan — jalur yang sering
 * dilalui terlihat lebih tebal/terang karena garis-garisnya menumpuk.
 * Bisa dinyalakan/dimatikan dari tombol Peta.
 */
public class HeatmapManager {

    private final List<Polyline> overlays = new ArrayList<>();
    private boolean shown = false;

    public boolean isShown() {
        return shown;
    }

    public void show(MapView mapView, List<ActivityModel> activities) {
        hide(mapView);
        if (mapView == null || activities == null) return;
        for (ActivityModel a : activities) {
            List<ActivityModel.RoutePoint> pts = a.safeRoutePoints();
            if (pts.size() < 2) continue;
            Polyline line = new Polyline();
            List<GeoPoint> geo = new ArrayList<>();
            for (ActivityModel.RoutePoint p : pts) geo.add(new GeoPoint(p.lat, p.lon));
            line.setPoints(geo);
            line.getOutlinePaint().setColor(Color.argb(90, 163, 230, 53));
            line.getOutlinePaint().setStrokeWidth(6f);
            mapView.getOverlays().add(line);
            overlays.add(line);
        }
        shown = true;
        mapView.invalidate();
    }

    public void hide(MapView mapView) {
        if (mapView != null) {
            for (Polyline p : overlays) mapView.getOverlays().remove(p);
        }
        overlays.clear();
        shown = false;
        if (mapView != null) mapView.invalidate();
    }
}
