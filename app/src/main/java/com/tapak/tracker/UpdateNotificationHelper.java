package com.tapak.tracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

/**
 * Notifikasi global update + dialog update.
 * Channel dibuat sekali; notifikasi punya aksi Download (mulai ApkInstaller)
 * dan Nanti (simpan versi yang diabaikan). Semua PendingIntent memakai
 * FLAG_IMMUTABLE (wajib Android 12+).
 */
public final class UpdateNotificationHelper {

    public static final String CHANNEL_UPDATE = "tapak_update";
    public static final String CHANNEL_TRACKING = "tapak_tracking";
    public static final String CHANNEL_REMINDER = "tapak_reminder";
    public static final int NOTIF_UPDATE_ID = 9001;
    public static final int NOTIF_TRACKING_ID = 9002;
    public static final int NOTIF_REMINDER_ID = 9003;

    private UpdateNotificationHelper() {
    }

    public static void createChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) return;
        nm.createNotificationChannel(new NotificationChannel(
                CHANNEL_UPDATE, "Update TAPAK", NotificationManager.IMPORTANCE_HIGH));
        nm.createNotificationChannel(new NotificationChannel(
                CHANNEL_TRACKING, "Pelacakan Aktivitas", NotificationManager.IMPORTANCE_LOW));
        NotificationChannel reminder = new NotificationChannel(
                CHANNEL_REMINDER, "Pengingat Olahraga", NotificationManager.IMPORTANCE_DEFAULT);
        reminder.setDescription("Pengingat jadwal olahraga harian");
        nm.createNotificationChannel(reminder);
    }

    /** Notifikasi global: muncul walau aplikasi tidak dibuka (via WorkManager). */
    public static void showUpdateNotification(Context context, UpdateChecker.UpdateInfo info) {
        createChannels(context);
        Intent download = new Intent(context, UpdateActionReceiver.class);
        download.setAction(UpdateActionReceiver.ACTION_DOWNLOAD);
        download.putExtra("apkUrl", info.apkUrl);
        download.putExtra("sha256", info.sha256);
        download.putExtra("versionName", info.versionName);
        PendingIntent piDownload = PendingIntent.getBroadcast(context, 1, download,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent later = new Intent(context, UpdateActionReceiver.class);
        later.setAction(UpdateActionReceiver.ACTION_LATER);
        later.putExtra("versionName", info.versionName);
        PendingIntent piLater = PendingIntent.getBroadcast(context, 2, later,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent openApp = new Intent(context, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent piOpen = PendingIntent.getActivity(context, 3, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(context, CHANNEL_UPDATE)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Update TAPAK v" + info.versionName + " tersedia")
                .setContentText(info.changelog != null && !info.changelog.isEmpty()
                        ? info.changelog : "Versi baru TAPAK tersedia.")
                .setStyle(new NotificationCompat.BigTextStyle().bigText(
                        "TAPAK v" + info.versionName + "\n" + info.changelog))
                .setContentIntent(piOpen)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .addAction(android.R.drawable.stat_sys_download, "Download", piDownload)
                .addAction(android.R.drawable.ic_delete, "Nanti", piLater);
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_UPDATE_ID, b.build());
        } catch (SecurityException ignored) {
            // Izin POST_NOTIFICATIONS (Android 13+) belum diberikan.
        }
    }

    /** Dialog di dalam aplikasi saat dibuka. */
    public static void showUpdateDialog(Activity activity, UpdateChecker.UpdateInfo info) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle("Update Tersedia: TAPAK v" + info.versionName)
                .setMessage("Catatan pembaruan:\n" + info.changelog
                        + "\n\nUnduh & pasang langsung dari aplikasi?")
                .setPositiveButton("Download & Pasang", (d, w) ->
                        ApkInstaller.downloadAndInstall(activity, info))
                .setNegativeButton("Nanti", (d, w) -> {
                    if (!info.forceUpdate) {
                        new SettingsManager(activity).setIgnoredUpdateVersion(info.versionName);
                    }
                });
        builder.setCancelable(!info.forceUpdate);
        try {
            builder.show();
        } catch (Exception ignored) {
        }
    }

    /** Notifikasi progres pelacakan (dipakai saat tracking aktif). */
    public static void showTrackingNotification(Context context, String text) {
        createChannels(context);
        Intent openApp = new Intent(context, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, 4, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder b = new NotificationCompat.Builder(context, CHANNEL_TRACKING)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("TAPAK sedang merekam")
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW);
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_TRACKING_ID, b.build());
        } catch (SecurityException ignored) {
        }
    }

    public static void cancelTrackingNotification(Context context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIF_TRACKING_ID);
        } catch (Exception ignored) {
        }
    }
}
