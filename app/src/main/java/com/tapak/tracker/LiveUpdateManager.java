package com.tapak.tracker;

import android.app.Activity;

import java.lang.ref.WeakReference;

/**
 * Kompatibilitas: API lama checkForUpdate() tetap ada agar MainActivity
 * tidak rusak, tapi implementasinya didelegasikan ke UpdateChecker
 * (WeakReference, executor, notifikasi global, download in-app).
 * v2.2.0: login dihapus — aplikasi langsung masuk ke MainActivity.
 *
 * Bug lama yang diperbaiki di sini:
 * - Activity dipegang kuat oleh Thread mentah -> leak bila Activity dihancurkan
 *   saat request jaringan masih jalan.
 * - Error jaringan ditelan diam-diam (catch kosong) dan tombol update hanya
 *   membuka browser tanpa verifikasi apa pun.
 */
public class LiveUpdateManager {

    private final WeakReference<Activity> activityRef;

    public LiveUpdateManager(Activity activity) {
        this.activityRef = new WeakReference<>(activity);
    }

    public void checkForUpdate() {
        Activity activity = activityRef.get();
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        new UpdateChecker(activity).checkAndShowDialog(activity);
    }
}
