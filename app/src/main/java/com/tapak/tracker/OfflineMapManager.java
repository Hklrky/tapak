package com.tapak.tracker;

import android.content.Context;
import android.widget.Toast;

import org.osmdroid.tileprovider.cachemanager.CacheManager;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.views.MapView;

/**
 * v2.2.0 (fitur 13) — Unduh peta offline per wilayah: mengunduh tile
 * peta untuk area yang sedang terlihat di layar (zoom saat ini ±2)
 * memakai CacheManager bawaan OSMDroid. Tile tersimpan di cache
 * aplikasi, jadi peta tetap tampil tanpa internet.
 */
public final class OfflineMapManager {

    private OfflineMapManager() {
    }

    /** Unduh tile area yang terlihat sekarang. Kembalikan false bila gagal mulai. */
    public static boolean downloadVisibleArea(Context context, MapView mapView) {
        if (context == null || mapView == null) return false;
        try {
            BoundingBox box = mapView.getBoundingBox();
            if (box == null) return false;
            double zoom = mapView.getZoomLevelDouble();
            int zoomMin = Math.max(10, (int) Math.floor(zoom) - 2);
            int zoomMax = Math.min(17, (int) Math.ceil(zoom) + 2);
            CacheManager cacheManager = new CacheManager(mapView);
            cacheManager.downloadAreaAsync(context, box, zoomMin, zoomMax,
                    new CacheManager.CacheManagerCallback() {
                        @Override
                        public void onTaskComplete() {
                            Toast.makeText(context, "Peta offline wilayah ini selesai diunduh.",
                                    Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onTaskFailed(int errors) {
                            Toast.makeText(context, "Unduh peta gagal (" + errors + " error).",
                                    Toast.LENGTH_LONG).show();
                        }

                        @Override
                        public void updateProgress(int progress, int currentZoomLevel,
                                                   int zoomMin, int zoomMax) {
                            // Progres dilaporkan lewat log; UI tidak diblokir.
                        }

                        @Override
                        public void downloadStarted() {
                        }

                        @Override
                        public void setPossibleTilesInArea(int total) {
                            Toast.makeText(context, "Mengunduh " + total + " tile peta…",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
            return true;
        } catch (Exception e) {
            Toast.makeText(context, "Gagal mengunduh peta: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            return false;
        }
    }

    /** Perkiraan jumlah tile untuk area terlihat (tanpa mengunduh). */
    public static int possibleTiles(MapView mapView) {
        try {
            BoundingBox box = mapView.getBoundingBox();
            if (box == null) return 0;
            double zoom = mapView.getZoomLevelDouble();
            int zoomMin = Math.max(10, (int) Math.floor(zoom) - 2);
            int zoomMax = Math.min(17, (int) Math.ceil(zoom) + 2);
            return new CacheManager(mapView).possibleTilesInArea(box, zoomMin, zoomMax);
        } catch (Exception ignored) {
            return 0;
        }
    }
}
