package com.tapak.tracker;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * v2.2.0 (fitur 14) — Waypoint berfoto: saat merekam, pengguna bisa
 * menandai titik di rute dengan foto + catatan singkat. Waypoint
 * tersimpan per aktivitas dan ditampilkan sebagai marker di peta.
 */
public class WaypointManager {

    public static class Waypoint {
        public double lat;
        public double lon;
        public String photoUri;
        public String note;

        public Waypoint(double lat, double lon, String photoUri, String note) {
            this.lat = lat;
            this.lon = lon;
            this.photoUri = photoUri != null ? photoUri : "";
            this.note = note != null ? note : "";
        }
    }

    private static final String PREFS = "TAPAK_WAYPOINTS";
    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    public WaypointManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public List<Waypoint> load(String activityId) {
        String json = prefs.getString("wp_" + activityId, null);
        if (json == null || json.trim().isEmpty()) return new ArrayList<>();
        try {
            Type type = new TypeToken<ArrayList<Waypoint>>() {
            }.getType();
            List<Waypoint> list = gson.fromJson(json, type);
            return list != null ? list : new ArrayList<>();
        } catch (Exception ignored) {
            return new ArrayList<>();
        }
    }

    public void save(String activityId, List<Waypoint> list) {
        prefs.edit().putString("wp_" + activityId,
                gson.toJson(list != null ? list : new ArrayList<>())).apply();
    }

    public void add(String activityId, Waypoint wp) {
        List<Waypoint> list = load(activityId);
        list.add(wp);
        save(activityId, list);
    }
}
