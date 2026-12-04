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
        if (!enabled || !ready || tts == null) return;
        try {
            String text = "Kilometer " + km + ". Waktu " + duration + ". Pace " + pace + " per kilometer.";
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tapak_km_" + km);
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
