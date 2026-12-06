package com.tapak.tracker;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/**
 * Voice feedback per km (TextToSpeech). Dibuat terpisah agar MainActivity
 * tidak memegang TTS secara langsung; shutdown() wajib dipanggil di onDestroy
 * (bug lama: resource TTS tidak pernah dilepas bila dipakai).
 */
public class VoiceFeedback {

    private TextToSpeech tts;
    private boolean ready = false;
    private boolean enabled = true;

    public VoiceFeedback(Context context) {
        try {
            tts = new TextToSpeech(context.getApplicationContext(), status -> {
                if (status == TextToSpeech.SUCCESS && tts != null) {
                    int r = tts.setLanguage(new Locale("id", "ID"));
                    ready = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED;
                }
            });
        } catch (Exception ignored) {
            tts = null;
        }
    }

    public void setEnabled(boolean v) {
        enabled = v;
    }

    /** Ucapkan ringkasan tiap km: jarak, waktu, pace. */
    public void announceKm(int km, String duration, String pace) {
        announceKmFull(km, duration, pace, 0, 0, true, false);
    }

    /**
     * v2.2.0 — pengumuman per km yang bisa dikustom: pace dan/atau detak
     * jantung ikut diumumkan bila diaktifkan di Pengaturan.
     */
    public void announceKmFull(int km, String duration, String pace,
                               int avgHr, int maxHr, boolean announcePace, boolean announceHr) {
        if (!enabled || !ready || tts == null) return;
        try {
            StringBuilder text = new StringBuilder();
            text.append("Kilometer ").append(km).append(". Waktu ").append(duration).append(".");
            if (announcePace) text.append(" Pace ").append(pace).append(" per kilometer.");
            if (announceHr && avgHr > 0) {
                text.append(" Detak jantung ").append(avgHr).append(" per menit, zona ")
                        .append(HeartRateZones.zoneOf(avgHr, maxHr)).append(".");
            }
            tts.speak(text.toString(), TextToSpeech.QUEUE_FLUSH, null, "tapak_km_" + km);
        } catch (Exception ignored) {
        }
    }

    /** Peringatan keluar dari zona detak target. */
    public void announceZoneWarning(int bpm, int zone) {
        if (!enabled || !ready || tts == null) return;
        try {
            tts.speak("Detak " + bpm + ", zona " + zone + " — kembali ke zona target.",
                    TextToSpeech.QUEUE_FLUSH, null, "tapak_zone");
        } catch (Exception ignored) {
        }
    }

    /** Peringatan keluar rute saat mengikuti rute GPX. */
    public void announceOffRoute(double distanceM) {
        if (!enabled || !ready || tts == null) return;
        try {
            tts.speak("Kamu keluar rute, " + (int) distanceM + " meter dari jalur.",
                    TextToSpeech.QUEUE_FLUSH, null, "tapak_offroute");
        } catch (Exception ignored) {
        }
    }

    public void announce(String text) {
        if (!enabled || !ready || tts == null || text == null) return;
        try {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tapak_msg");
        } catch (Exception ignored) {
        }
    }

    public void shutdown() {
        try {
            if (tts != null) {
                tts.stop();
                tts.shutdown();
            }
        } catch (Exception ignored) {
        }
        tts = null;
        ready = false;
    }
}
