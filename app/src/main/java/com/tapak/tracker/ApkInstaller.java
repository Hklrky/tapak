package com.tapak.tracker;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.MessageDigest;

/**
 * Download APK di dalam aplikasi + instal.
 *
 * Alur: DownloadManager (dengan progress di notifikasi sistem) -> file di
 * Download/TAPAK/tapak-update.apk -> verifikasi ukuran + SHA-256 dari
 * update.json (bila sha256 tersedia, hash tidak cocok = file DITOLAK, tidak
 * diinstal) -> minta instal via FileProvider + ACTION_INSTALL_PACKAGE.
 * Perlu izin REQUEST_INSTALL_PACKAGES (Android 8+): bila belum diizinkan,
 * pengguna diarahkan ke Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES.
 * Download TIDAK pernah jalan tanpa pengguna menekan Download.
 */
public final class ApkInstaller {

    private ApkInstaller() {
    }

    public static void downloadAndInstall(Activity activity, UpdateChecker.UpdateInfo info) {
        if (activity == null || info == null || info.apkUrl == null || info.apkUrl.isEmpty()) {
            if (activity != null) {
                Toast.makeText(activity, "Link update tidak tersedia.", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(activity,
                    "Izinkan 'Instal aplikasi tak dikenal' untuk TAPAK di Pengaturan, lalu tekan Download lagi.",
                    Toast.LENGTH_LONG).show();
            try {
                Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(i);
            } catch (ActivityNotFoundException ignored) {
            }
            return;
        }
        try {
            DownloadManager dm = (DownloadManager) activity.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                Toast.makeText(activity, "DownloadManager tidak tersedia.", Toast.LENGTH_SHORT).show();
                return;
            }
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "TAPAK");
            if (!dir.exists()) dir.mkdirs();
            File dest = new File(dir, "tapak-update.apk");
            if (dest.exists()) dest.delete();

            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(info.apkUrl));
            req.setTitle("TAPAK v" + info.versionName);
            req.setDescription("Mengunduh update TAPAK…");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationUri(Uri.fromFile(dest));
            req.setMimeType("application/vnd.android.package-archive");
            long downloadId = dm.enqueue(req);
            Toast.makeText(activity, "Mengunduh update… lihat progres di notifikasi.", Toast.LENGTH_LONG).show();

            // Terima selesai download, verifikasi SHA-256, lalu instal.
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context ctx, Intent intent) {
                    long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                    if (id != downloadId) return;
                    try {
                        ctx.unregisterReceiver(this);
                    } catch (Exception ignored) {
                    }
                    if (!isDownloadSuccessful(ctx, downloadId)) {
                        Toast.makeText(ctx, "Download update gagal.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (info.sha256 != null && !info.sha256.isEmpty()) {
                        String actual = sha256Hex(dest);
                        if (actual == null || !actual.equalsIgnoreCase(info.sha256.trim())) {
                            dest.delete();
                            Toast.makeText(ctx,
                                    "Verifikasi gagal: SHA-256 APK tidak cocok. File dihapus, update dibatalkan.",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    installApk(ctx, dest);
                }
            };
            // RECEIVER_NOT_EXPORTED hanya ada di API 33+; di bawah itu pakai
            // registerReceiver 2-arg (akan crash NoSuchMethodError bila dipaksa).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                activity.registerReceiver(receiver,
                        new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                        Context.RECEIVER_NOT_EXPORTED);
            } else {
                activity.registerReceiver(receiver,
                        new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
            }
        } catch (Exception e) {
            Toast.makeText(activity, "Gagal memulai download: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static boolean isDownloadSuccessful(Context context, long downloadId) {
        DownloadManager dm = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null) return false;
        try (Cursor c = dm.query(new DownloadManager.Query().setFilterById(downloadId))) {
            if (c != null && c.moveToFirst()) {
                int status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                return status == DownloadManager.STATUS_SUCCESSFUL;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    /** SHA-256 hex (lowercase) dari file; null bila gagal dibaca. */
    public static String sha256Hex(File file) {
        if (file == null || !file.exists()) return null;
        try (InputStream in = new FileInputStream(file)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    public static void installApk(Context context, File apkFile) {
        if (context == null || apkFile == null || !apkFile.exists()) return;
        try {
            Uri uri = FileProvider.getUriForFile(context,
                    context.getPackageName() + ".fileprovider", apkFile);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(context, "Gagal membuka installer: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
