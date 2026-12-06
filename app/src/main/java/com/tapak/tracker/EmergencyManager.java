package com.tapak.tracker;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.telephony.SmsManager;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;

import java.util.Locale;

/**
 * v2.2.0 (fitur 8) — SOS darurat: dari satu tombol, pengguna bisa
 * menelepon nomor darurat, membagikan lokasi live lewat aplikasi chat,
 * atau mengirim SMS lokasi ke kontak darurat (bila izin SMS diberikan).
 * Tidak ada SMS yang dikirim tanpa izin dan tanpa ketukan pengguna.
 */
public final class EmergencyManager {

    private EmergencyManager() {
    }

    public static final int REQ_SMS = 201;

    public static String sosMessage(double lat, double lon) {
        return String.format(Locale.US,
                "DARURAT — Saya butuh bantuan! Lokasi saya: https://maps.google.com/?q=%.6f,%.6f",
                lat, lon);
    }

    /** Dialog SOS dengan 3 pilihan aksi. */
    public static void showSosDialog(Activity activity, double lat, double lon, String sosContact) {
        if (activity == null) return;
        String[] options = {
                "📞 Telepon Darurat (112)",
                "📍 Bagikan Lokasi Darurat",
                "✉️ SMS Lokasi ke Kontak Darurat"
        };
        new AlertDialog.Builder(activity)
                .setTitle("SOS Darurat")
                .setMessage("Pilih tindakan darurat. Lokasi kamu saat ini akan dibagikan.")
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        Intent i = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"));
                        activity.startActivity(i);
                    } else if (which == 1) {
                        Intent i = new Intent(Intent.ACTION_SEND);
                        i.setType("text/plain");
                        i.putExtra(Intent.EXTRA_TEXT, sosMessage(lat, lon));
                        activity.startActivity(Intent.createChooser(i, "Bagikan lokasi darurat"));
                    } else {
                        sendSosSms(activity, sosContact, lat, lon);
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    public static void sendSosSms(Activity activity, String phone, double lat, double lon) {
        if (phone == null || phone.trim().isEmpty()) {
            Toast.makeText(activity, "Isi dulu nomor kontak darurat di Pengaturan.", Toast.LENGTH_LONG).show();
            return;
        }
        if (ActivityCompat.checkSelfPermission(activity, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(activity,
                    new String[]{Manifest.permission.SEND_SMS}, REQ_SMS);
            Toast.makeText(activity, "Berikan izin SMS, lalu ketuk SOS lagi.", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            SmsManager.getDefault().sendTextMessage(phone.trim(), null, sosMessage(lat, lon), null, null);
            Toast.makeText(activity, "SMS darurat terkirim ke " + phone, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(activity, "Gagal kirim SMS: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /** Bagikan lokasi live (tautan Google Maps) ke aplikasi apa pun. */
    public static void shareLiveLocation(Context context, double lat, double lon) {
        if (context == null) return;
        String text = String.format(Locale.US,
                "📍 Lokasi live saya (TAPAK): https://maps.google.com/?q=%.6f,%.6f",
                lat, lon);
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, text);
        context.startActivity(Intent.createChooser(i, "Bagikan lokasi live"));
    }
}
