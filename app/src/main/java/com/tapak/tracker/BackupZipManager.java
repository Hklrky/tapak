package com.tapak.tracker;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * v2.2.0 (fitur 36) — Backup cloud lokal (ZIP): seluruh data TAPAK
 * (riwayat aktivitas JSON + semua pengaturan) dikemas jadi satu file
 * ZIP yang bisa dibagikan / disimpan di cloud pribadi pengguna
 * (Drive, dll.). Pulihkan dari ZIP mengembalikan riwayat + pengaturan.
 */
public final class BackupZipManager {

    private BackupZipManager() {
    }

    /** Tulis backup ZIP ke folder privat; kembalikan File-nya. */
    public static File exportZip(Context context, List<ActivityModel> list) throws Exception {
        ActivityStore store = new ActivityStore(context);
        String activitiesJson = store.toJson(list);
        String settingsJson = exportSettingsJson(context);
        File dir = new File(context.getExternalFilesDir(null), "backup");
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("Tidak bisa membuat folder backup");
        File file = new File(dir, "tapak-backup-" + System.currentTimeMillis() + ".zip");
        try (FileOutputStream fos = new FileOutputStream(file);
             ZipOutputStream zos = new ZipOutputStream(fos)) {
            ZipEntry e1 = new ZipEntry("activities.json");
            zos.putNextEntry(e1);
            zos.write(activitiesJson.getBytes("UTF-8"));
            zos.closeEntry();
            ZipEntry e2 = new ZipEntry("settings.json");
            zos.putNextEntry(e2);
            zos.write(settingsJson.getBytes("UTF-8"));
            zos.closeEntry();
            ZipEntry e3 = new ZipEntry("tapak-version.txt");
            zos.putNextEntry(e3);
            zos.write("TAPAK 2.2.0 backup".getBytes("UTF-8"));
            zos.closeEntry();
        }
        return file;
    }

    private static String exportSettingsJson(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(SettingsManager.PREFS, Context.MODE_PRIVATE);
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(e.getKey()).append("\":");
            Object v = e.getValue();
            if (v instanceof String) {
                sb.append("\"").append(((String) v).replace("\\", "\\\\").replace("\"", "\\\"")).append("\"");
            } else if (v instanceof Boolean || v instanceof Number) {
                sb.append(v.toString());
            } else {
                sb.append("\"").append(String.valueOf(v)).append("\"");
            }
        }
        sb.append("}");
        return sb.toString();
    }

    /** Baca ZIP backup; kembalikan daftar aktivitas (pengaturan dipulihkan juga). */
    public static List<ActivityModel> importZip(Context context, InputStream in) throws Exception {
        String activitiesJson = null;
        String settingsJson = null;
        try (ZipInputStream zis = new ZipInputStream(in)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = zis.read(buf)) > 0) baos.write(buf, 0, n);
                String content = baos.toString("UTF-8");
                if ("activities.json".equals(entry.getName())) activitiesJson = content;
                else if ("settings.json".equals(entry.getName())) settingsJson = content;
                zis.closeEntry();
            }
        }
        if (settingsJson != null) importSettingsJson(context, settingsJson);
        if (activitiesJson == null) throw new Exception("File ZIP bukan backup TAPAK (tanpa activities.json).");
        File tmp = new File(context.getCacheDir(), "restore-zip.json");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(activitiesJson.getBytes("UTF-8"));
        }
        return new ActivityStore(context).readBackupFile(tmp);
    }

    private static void importSettingsJson(Context context, String json) {
        try {
            org.json.JSONObject obj = new org.json.JSONObject(json);
            SharedPreferences prefs = context.getApplicationContext()
                    .getSharedPreferences(SettingsManager.PREFS, Context.MODE_PRIVATE);
            SharedPreferences.Editor ed = prefs.edit();
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                Object v = obj.get(key);
                if (v instanceof Boolean) ed.putBoolean(key, (Boolean) v);
                else if (v instanceof Integer) ed.putInt(key, (Integer) v);
                else if (v instanceof Long) ed.putLong(key, (Long) v);
                else if (v instanceof Double) ed.putFloat(key, ((Double) v).floatValue());
                else ed.putString(key, String.valueOf(v));
            }
            ed.apply();
        } catch (Exception ignored) {
        }
    }
}
