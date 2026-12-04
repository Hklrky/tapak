package com.tapak.tracker;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationManagerCompat;

/**
 * Menerima aksi dari notifikasi update (tombol Download / Nanti).
 * Diekspor=false di manifest — hanya bisa dipicu dari aplikasi sendiri.
 */
public class UpdateActionReceiver extends BroadcastReceiver {

    public static final String ACTION_DOWNLOAD = "com.tapak.tracker.ACTION_DOWNLOAD_UPDATE";
    public static final String ACTION_LATER = "com.tapak.tracker.ACTION_LATER_UPDATE";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        if (ACTION_LATER.equals(action)) {
            String version = intent.getStringExtra("versionName");
            if (version != null) new SettingsManager(context).setIgnoredUpdateVersion(version);
            NotificationManagerCompat.from(context).cancel(UpdateNotificationHelper.NOTIF_UPDATE_ID);
        } else if (ACTION_DOWNLOAD.equals(action)) {
            NotificationManagerCompat.from(context).cancel(UpdateNotificationHelper.NOTIF_UPDATE_ID);
            UpdateChecker.UpdateInfo info = new UpdateChecker.UpdateInfo();
            info.apkUrl = intent.getStringExtra("apkUrl");
            info.sha256 = intent.getStringExtra("sha256");
            info.versionName = intent.getStringExtra("versionName");
            // Buka MainActivity; MainActivity memeriksa pending update dan
            // langsung memulai download (pengguna sudah menekan Download).
            Intent open = new Intent(context, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            open.putExtra("pending_update_apk", info.apkUrl);
            open.putExtra("pending_update_sha256", info.sha256);
            open.putExtra("pending_update_version", info.versionName);
            context.startActivity(open);
        }
    }
}
