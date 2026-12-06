package com.tapak.tracker;

import android.content.Context;
import android.media.AudioManager;
import android.view.KeyEvent;

/**
 * v2.2.0 (fitur 29) — Kontrol musik di layar rekam: mengirim tombol
 * media standar Android (play/pause, lagu berikutnya/sebelumnya) ke
 * pemutar musik yang sedang aktif (Spotify, YouTube Music, dll.) —
 * tanpa perlu membuka pemutarnya. Memakai AudioManager bawaan.
 */
public final class MusicControls {

    private MusicControls() {
    }

    private static void sendKey(Context context, int keyCode) {
        try {
            AudioManager am = (AudioManager) context.getApplicationContext()
                    .getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            KeyEvent down = new KeyEvent(KeyEvent.ACTION_DOWN, keyCode);
            KeyEvent up = new KeyEvent(KeyEvent.ACTION_UP, keyCode);
            am.dispatchMediaKeyEvent(down);
            am.dispatchMediaKeyEvent(up);
        } catch (Exception ignored) {
        }
    }

    public static void togglePlayPause(Context context) {
        sendKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
    }

    public static void nextTrack(Context context) {
        sendKey(context, KeyEvent.KEYCODE_MEDIA_NEXT);
    }

    public static void previousTrack(Context context) {
        sendKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS);
    }
}
