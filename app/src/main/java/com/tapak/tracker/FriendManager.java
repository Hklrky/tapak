package com.tapak.tracker;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * v2.2.0 (fitur 22 & 23) — Teman & grup lokal: daftar teman disimpan
 * di HP (nama + total km minggu ini, diisi manual atau dari file yang
 * mereka bagikan). Dipakai untuk tantangan mingguan + papan peringkat
 * lokal. Tidak ada server, tidak ada akun — semua data milik pengguna.
 */
public class FriendManager {

    public static class Friend {
        public String name;
        public double weeklyKm;

        public Friend(String name, double weeklyKm) {
            this.name = name;
            this.weeklyKm = weeklyKm;
        }
    }

    private static final String PREFS = "TAPAK_FRIENDS";
    private static final String KEY = "friends_json";
    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    public FriendManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public List<Friend> load() {
        String json = prefs.getString(KEY, null);
        if (json == null || json.trim().isEmpty()) return new ArrayList<>();
        try {
            Type type = new TypeToken<ArrayList<Friend>>() {
            }.getType();
            List<Friend> list = gson.fromJson(json, type);
            return list != null ? list : new ArrayList<>();
        } catch (Exception ignored) {
            return new ArrayList<>();
        }
    }

    public void save(List<Friend> list) {
        prefs.edit().putString(KEY, gson.toJson(list != null ? list : new ArrayList<>())).apply();
    }

    public void addFriend(String name, double weeklyKm) {
        if (name == null || name.trim().isEmpty()) return;
        List<Friend> list = load();
        list.add(new Friend(name.trim(), Math.max(0, weeklyKm)));
        save(list);
    }

    public void removeFriend(int index) {
        List<Friend> list = load();
        if (index >= 0 && index < list.size()) {
            list.remove(index);
            save(list);
        }
    }

    public void updateWeeklyKm(String name, double weeklyKm) {
        List<Friend> list = load();
        for (Friend f : list) {
            if (f.name.equals(name)) {
                f.weeklyKm = Math.max(0, weeklyKm);
                break;
            }
        }
        save(list);
    }
}
