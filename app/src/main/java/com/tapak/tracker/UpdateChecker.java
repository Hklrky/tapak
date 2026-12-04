package com.tapak.tracker;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pemeriksa update REALTIME (pengganti LiveUpdateManager yang lama).
 *
 * Perbaikan atas LiveUpdateManager lama:
 * - LiveUpdateManager memegang Activity secara kuat (memory leak) dan memakai
 *   Thread mentah tanpa executor; di sini Activity dipegang WeakReference dan
 *   thread dikelola ExecutorService tunggal.
 * - Dulu hanya dialog saat aplikasi dibuka dan tombolnya membuka browser;
 *   sekarang ada NOTIFIKASI GLOBAL (channel update) dengan tombol Download /
 *   Nanti, download di dalam aplikasi + verifikasi SHA-256, dan pengecekan
 *   berkala via WorkManager (UpdateCheckWorker, tiap 6 jam).
 * - v2.1.0: sumber utama update.json adalah ASSET di GitHub Release terbaru
 *   (https://github.com/Hklrky/tapak/releases/latest/download/update.json)
 *   — APK tidak lagi disimpan di repo, jadi tidak ada lagi update.json di
 *   root repo. Fallback: GitHub Releases API
 *   https://api.github.com/repos/Hklrky/tapak/releases/latest
 *   (tag_name -> versionName, body -> changelog, assets -> apk_url).
 * - Mendukung force_update: bila true, dialog tidak bisa ditutup tanpa update.
 * - Versi yang sudah ditekan "Nanti" tidak ditampilkan lagi (SettingsManager).
 *
 * FCM TIDAK dipakai: Firebase Cloud Messaging butuh server pengirim + token
 * per perangkat; update TAPAK cukup dicek berkala dari perangkat (pull) lewat
 * WorkManager + notifikasi lokal — lebih sederhana, tanpa biaya server, dan
 * tetap "global" (muncul walau aplikasi tidak dibuka, selama WorkManager jalan).
 */
public class UpdateChecker {

    public static final String UPDATE_JSON_URL =
            "https://github.com/Hklrky/tapak/releases/latest/download/update.json";
    public static final String RELEASES_API_URL =
            "https://api.github.com/repos/Hklrky/tapak/releases/latest";

    /** Data update yang berhasil dibaca dari server. */
    public static class UpdateInfo {
        public int versionCode;
        public String versionName = "";
        public String changelog = "";
        public String apkUrl = "";
        public String sha256 = "";
        public int minSdk = 26;
        public boolean forceUpdate = false;

        public boolean isNewerThan(int currentCode) {
            return versionCode > currentCode && apkUrl != null && !apkUrl.isEmpty();
        }
    }

    public interface Callback {
        void onResult(UpdateInfo info); // info == null bila tidak ada update / gagal
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private final WeakReference<Context> contextRef;

    public UpdateChecker(Context context) {
        this.contextRef = new WeakReference<>(context.getApplicationContext());
    }

    /** Cek update; callback dipanggil di thread background — panggil UI dari pemanggil. */
    public void checkAsync(Callback callback) {
        EXECUTOR.execute(() -> {
            UpdateInfo info = fetchUpdateInfo();
            if (callback != null) callback.onResult(info);
        });
    }

    /** Cek + tampilkan notifikasi global bila ada update (dipakai WorkManager & MainActivity). */
    public void checkAndNotify() {
        Context ctx = contextRef.get();
        if (ctx == null) return;
        checkAsync(info -> {
            Context c = contextRef.get();
            if (c == null || info == null) return;
            SettingsManager settings = new SettingsManager(c);
            settings.setLastUpdateCheckMs(System.currentTimeMillis());
            if (!info.isNewerThan(getCurrentVersionCode(c))) return;
            if (info.versionName.equals(settings.ignoredUpdateVersion()) && !info.forceUpdate) return;
            UpdateNotificationHelper.showUpdateNotification(c, info);
        });
    }

    /** Cek + tampilkan dialog di Activity (dipakai saat aplikasi dibuka). */
    public void checkAndShowDialog(Activity activity) {
        WeakReference<Activity> actRef = new WeakReference<>(activity);
        checkAsync(info -> {
            Activity act = actRef.get();
            if (act == null || act.isFinishing() || act.isDestroyed() || info == null) return;
            if (!info.isNewerThan(getCurrentVersionCode(act))) return;
            SettingsManager settings = new SettingsManager(act);
            if (info.versionName.equals(settings.ignoredUpdateVersion()) && !info.forceUpdate) return;
            act.runOnUiThread(() -> {
                Activity a = actRef.get();
                if (a != null && !a.isFinishing() && !a.isDestroyed()) {
                    UpdateNotificationHelper.showUpdateDialog(a, info);
                }
            });
        });
    }

    public static int getCurrentVersionCode(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) return (int) info.getLongVersionCode();
            return info.versionCode;
        } catch (Exception e) {
            return 1;
        }
    }

    /** Coba asset update.json di rilis terbaru dulu, fallback ke Releases API. Kembalikan null bila gagal. */
    public UpdateInfo fetchUpdateInfo() {
        UpdateInfo fromJson = fetchFromUrl(UPDATE_JSON_URL, false);
        if (fromJson != null && fromJson.versionCode > 0) return fromJson;
        return fetchFromUrl(RELEASES_API_URL, true);
    }

    private UpdateInfo fetchFromUrl(String urlStr, boolean isReleasesApi) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr + (isReleasesApi ? "" : "?t=" + System.currentTimeMillis()));
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setUseCaches(false);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "TAPAK-UpdateChecker");
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
            }
            JSONObject json = new JSONObject(sb.toString());
            UpdateInfo info = new UpdateInfo();
            if (isReleasesApi) {
                // tag_name "v2.0.0" -> versionName "2.0.0"; versionCode tidak ada di API,
                // jadi ambil dari angka tag bila ada, kalau tidak pakai 0 (tidak dianggap baru
                // kecuali update.json tersedia — update.json tetap sumber utama).
                String tag = json.optString("tag_name", "");
                info.versionName = tag.startsWith("v") ? tag.substring(1) : tag;
                info.changelog = json.optString("body", "Versi baru TAPAK tersedia.");
                info.versionCode = parseVersionCodeFromTag(tag);
                if (json.has("assets")) {
                    org.json.JSONArray assets = json.getJSONArray("assets");
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.getJSONObject(i);
                        String name = a.optString("name", "");
                        if (name.endsWith(".apk")) {
                            info.apkUrl = a.optString("browser_download_url", "");
                            break;
                        }
                    }
                }
            } else {
                info.versionCode = json.optInt("versionCode", 0);
                info.versionName = json.optString("versionName", "");
                info.changelog = json.optString("changelog", "Versi baru TAPAK tersedia.");
                info.apkUrl = json.optString("apkUrl", json.optString("apk_url", ""));
                info.sha256 = json.optString("sha256", "");
                info.minSdk = json.optInt("min_sdk", json.optInt("minSdk", 26));
                info.forceUpdate = json.optBoolean("force_update", json.optBoolean("forceUpdate", false));
            }
            return info;
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** "v2.0.0" -> 20000 (major*10000 + minor*100 + patch), untuk fallback API. */
    private static int parseVersionCodeFromTag(String tag) {
        try {
            String t = tag.startsWith("v") ? tag.substring(1) : tag;
            String[] p = t.split("\\.");
            int major = p.length > 0 ? Integer.parseInt(p[0]) : 0;
            int minor = p.length > 1 ? Integer.parseInt(p[1]) : 0;
            int patch = p.length > 2 ? Integer.parseInt(p[2].replaceAll("[^0-9]", "")) : 0;
            return major * 10000 + minor * 100 + patch;
        } catch (Exception e) {
            return 0;
        }
    }
}
