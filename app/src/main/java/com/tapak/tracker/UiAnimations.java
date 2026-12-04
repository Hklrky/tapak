package com.tapak.tracker;

import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;

/**
 * TAPAK v2.1.0 — kumpulan animasi tampilan supaya aplikasi terasa hidup
 * dan luwes, bukan kaku. Hanya tampilan: tidak menyentuh logika GPS,
 * perekaman, atau autentikasi. Semua animasi memakai API Android standar
 * (ViewPropertyAnimator / ObjectAnimator), tanpa dependensi baru.
 */
public final class UiAnimations {

    private UiAnimations() {
    }

    /** Efek tekan: view mengecil sedikit saat ditekan, kembali saat dilepas. */
    public static void pressScale(final View view) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                    break;
                default:
                    break;
            }
            return false; // biarkan onClick tetap jalan
        });
    }

    /** Masuk halus: naik sedikit + fade, dengan jeda (untuk animasi bertahap). */
    public static void fadeSlideIn(View view, long startDelayMs) {
        if (view == null) return;
        view.setAlpha(0f);
        view.setTranslationY(28f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(startDelayMs)
                .setDuration(420)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    /** Masuk halus dari atas (untuk header). */
    public static void fadeSlideDown(View view, long startDelayMs) {
        if (view == null) return;
        view.setAlpha(0f);
        view.setTranslationY(-24f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(startDelayMs)
                .setDuration(420)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    /** Logo mengambang: naik-turun lembut berulang (dipakai di layar login). */
    public static ObjectAnimator floatLoop(View view, float distanceDp, long durationMs) {
        if (view == null) return null;
        float distancePx = view.getResources().getDisplayMetrics().density * distanceDp;
        ObjectAnimator anim = ObjectAnimator.ofFloat(view, "translationY", 0f, -distancePx, 0f);
        anim.setDuration(durationMs);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setRepeatMode(ValueAnimator.RESTART);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.start();
        return anim;
    }

    /** Denyut kecil sekali (misal saat mode olahraga diganti). */
    public static void pulse(View view) {
        if (view == null) return;
        view.animate()
                .scaleX(1.04f).scaleY(1.04f).setDuration(140)
                .withEndAction(() -> view.animate().scaleX(1f).scaleY(1f).setDuration(180).start())
                .start();
    }

    /** Perubahan warna tombol yang halus (bukan lompat langsung). */
    public static void animateButtonTint(Button button, String toColorHex) {
        if (button == null || toColorHex == null) return;
        try {
            ColorStateList current = button.getBackgroundTintList();
            int from = current != null ? current.getDefaultColor() : Color.parseColor("#22C55E");
            int to = Color.parseColor(toColorHex);
            if (from == to) return;
            ValueAnimator anim = ValueAnimator.ofObject(new ArgbEvaluator(), from, to);
            anim.setDuration(300);
            anim.addUpdateListener(a -> button.setBackgroundTintList(
                    ColorStateList.valueOf((Integer) a.getAnimatedValue())));
            anim.start();
        } catch (Exception ignored) {
            try {
                button.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(toColorHex)));
            } catch (Exception ignored2) {
            }
        }
    }
}
