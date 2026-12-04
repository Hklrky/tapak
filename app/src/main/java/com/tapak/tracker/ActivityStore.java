package com.tapak.tracker;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Penyimpanan riwayat — perbaikan bug SharedPreferences yang rapuh:
 * - JSON rusak / "null" tidak lagi membuat activityList null (NPE di mana-mana);
 *   data rusak dipindah ke key cadangan "activities_corrupt_backup" agar bisa
 *   dipulihkan, lalu list dikosongkan dengan aman.
 * - Selalu ada salinan cadangan (backup file + key "activities_backup").
 * - Backup/restore JSON penuh (fitur #23), diekspor ke folder privat aplikasi
 *   lalu dibagikan lewat ShareHelper (tanpa izin storage lama).
 */
public class ActivityStore {

    public static final String PREFS = "TAPAK_PREFS";
    private static final String KEY_ACTIVITIES = "activities";
    private static final String KEY_BACKUP = "activities_backup";
    private static final String KEY_CORRUPT = "activities_corrupt_backup";

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    public ActivityStore(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Muat riwayat; TIDAK PERNAH kembalikan null. */
    public List<ActivityModel> load() {
        String json = prefs.getString(KEY_ACTIVITIES, null);
        if (json == null || json.trim().isEmpty() || "null".equals(json.trim())) {
            return new ArrayList<>();
        }
        try {
            Type type = new TypeToken<ArrayList<ActivityModel>>() {
            }.getType();
            List<ActivityModel> list = gson.fromJson(json, type);
            if (list == null) return new ArrayList<>();
            // Bersihkan entri null / tanpa id (data setengah rusak).
            List<ActivityModel> clean = new ArrayList<>();
            for (ActivityModel a : list) {
                if (a != null && a.id != null) clean.add(a);
            }
            return clean;
        } catch (JsonSyntaxException e) {
            // Simpan data rusak untuk pemulihan manual, jangan hapus diam-diam.
            prefs.edit().putString(KEY_CORRUPT, json).apply();
            return new ArrayList<>();
        }
    }

    /** Simpan + tulis cadangan. Dipanggil di thread UI aman (apply async). */
    public void save(List<ActivityModel> list) {
        if (list == null) list = new ArrayList<>();
        String json = gson.toJson(list);
        String old = prefs.getString(KEY_ACTIVITIES, null);
        SharedPreferences.Editor ed = prefs.edit().putString(KEY_ACTIVITIES, json);
        if (old != null && !old.isEmpty()) ed.putString(KEY_BACKUP, old);
        ed.apply();
    }

    public String corruptBackupJson() {
        return prefs.getString(KEY_CORRUPT, null);
    }

    public String toJson(List<ActivityModel> list) {
        return gson.toJson(list != null ? list : new ArrayList<>());
    }

    /** Tulis backup JSON ke file privat aplikasi; kembalikan File-nya. */
    public File writeBackupFile(Context context, List<ActivityModel> list) throws Exception {
        File dir = new File(context.getExternalFilesDir(null), "backup");
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("Tidak bisa membuat folder backup");
        File file = new File(dir, "tapak-backup-" + System.currentTimeMillis() + ".json");
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(toJson(list).getBytes(StandardCharsets.UTF_8));
        }
        return file;
    }

    /** Baca backup JSON dari file; kembalikan list (kosong bila rusak). */
    public List<ActivityModel> readBackupFile(File file) {
        if (file == null || !file.exists()) return new ArrayList<>();
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] bytes = new byte[(int) file.length()];
            int read = in.read(bytes);
            if (read <= 0) return new ArrayList<>();
            String json = new String(bytes, 0, read, StandardCharsets.UTF_8);
            Type type = new TypeToken<ArrayList<ActivityModel>>() {
            }.getType();
            List<ActivityModel> list = gson.fromJson(json, type);
            return list != null ? list : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
