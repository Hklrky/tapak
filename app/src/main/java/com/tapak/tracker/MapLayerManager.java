package com.tapak.tracker;

import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.views.MapView;

/**
 * v2.2.0 (fitur 12) — Layer peta: jalan (OSM), sepeda (CycleMap),
 * satelit (Esri World Imagery), dan transportasi. Diganti dari tombol
 * Peta di layar rekam; pilihan tersimpan di Pengaturan.
 */
public final class MapLayerManager {

    private MapLayerManager() {
    }

    public static final String LAYER_STREET = "street";
    public static final String LAYER_CYCLE = "cycle";
    public static final String LAYER_SATELLITE = "satellite";
    public static final String LAYER_TRANSPORT = "transport";

    public static final String[] LAYERS = {LAYER_STREET, LAYER_CYCLE, LAYER_SATELLITE, LAYER_TRANSPORT};
    public static final String[] LAYER_NAMES = {"Jalan (OSM)", "Sepeda", "Satelit", "Transportasi"};

    public static String nextLayer(String current) {
        for (int i = 0; i < LAYERS.length; i++) {
            if (LAYERS[i].equals(current)) return LAYERS[(i + 1) % LAYERS.length];
        }
        return LAYER_CYCLE;
    }

    public static String layerName(String layer) {
        for (int i = 0; i < LAYERS.length; i++) {
            if (LAYERS[i].equals(layer)) return LAYER_NAMES[i];
        }
        return LAYER_NAMES[0];
    }

    public static void apply(MapView mapView, String layer) {
        if (mapView == null) return;
        try {
            if (LAYER_CYCLE.equals(layer)) {
                // osmdroid 6.1.20 tidak lagi menyediakan TileSourceFactory.CYCLEMAP;
                // pakai ubin Humanitarian OSM (ramah pesepeda/pejalan, gratis).
                OnlineTileSourceBase hot = new XYTileSource("OSMHumanitarian",
                        0, 19, 256, ".png",
                        new String[]{"https://tile.openstreetmap.fr/hot/"});
                mapView.setTileSource(hot);
            } else if (LAYER_SATELLITE.equals(layer)) {
                OnlineTileSourceBase esri = new XYTileSource("EsriWorldImagery",
                        0, 19, 256, ".jpg",
                        new String[]{"https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"});
                mapView.setTileSource(esri);
            } else if (LAYER_TRANSPORT.equals(layer)) {
                mapView.setTileSource(TileSourceFactory.PUBLIC_TRANSPORT);
            } else {
                mapView.setTileSource(TileSourceFactory.MAPNIK);
            }
            mapView.invalidate();
        } catch (Exception ignored) {
        }
    }
}
