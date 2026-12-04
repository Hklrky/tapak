package com.tapak.tracker;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.core.content.FileProvider;

import java.io.File;
import java.util.Locale;

/**
 * Bagikan aktivitas (teks / file GPX / CSV / PNG / backup JSON) lewat
 * Intent berbagi Android. File dibagikan via FileProvider — bukan path
 * mentah — agar tidak crash FileUriExposedException di Android 7+.
 */
public final class ShareHelper {

    private ShareHelper() {
    }

    public static void shareText(Context context, ActivityModel item) {
        if (context == null || item == null) return;
        String text = String.format(Locale.US,
                "🏃 %s — %s\n📏 %.2f km • ⏱ %s • ⚡ Pace %s • 🔥 %d kkal\n#TAPAK",
                item.title != null ? item.title : "Aktivitas TAPAK",
                item.sportType != null ? item.sportType : "",
                item.distanceKm, item.durationStr != null ? item.durationStr : "-",
                item.paceStr != null ? item.paceStr : "-", item.calories);
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, text);
        context.startActivity(Intent.createChooser(i, "Bagikan aktivitas"));
    }

    public static void shareFile(Context context, File file, String mimeType, String title) {
        if (context == null || file == null || !file.exists()) return;
        try {
            Uri uri = FileProvider.getUriForFile(context,
                    context.getPackageName() + ".fileprovider", file);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(mimeType);
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(Intent.createChooser(i, title));
        } catch (Exception ignored) {
            // FileProvider belum terdaftar di manifest -> fallback teks.
            shareText(context, null);
        }
    }
}
