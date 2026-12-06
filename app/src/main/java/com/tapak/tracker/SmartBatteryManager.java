package com.tapak.tracker;

import android.app.Activity;
import android.view.WindowManager;

/**
 * v2.2.0 (fitur 30) — Mode hemat baterai pintar: interval GPS
 * menyesuaikan kecepatan (lambat bila diam, cepat bila bergerak) dan
 * layar bisa diredupkan otomatis saat merekam. Lebih hemat daripada
 * mode hemat lama yang intervalnya tetap.
 */
public final class SmartBatteryManager {

    private SmartBatteryManager() {
    }

    /** Interval GPS (ms) dari kecepatan saat ini. */
    public static long gpsIntervalMs(double speedKmh, boolean batterySaver, boolean smartBattery) {
        if (!smartBattery) {
            return batterySaver ? 5000L : 1000L;
        }
        if (speedKmh < 1.0) return 8000L;      // diam: sangat jarang
        if (speedKmh < 6.0) return 3000L;      // jalan pelan
        if (batterySaver) return 3000L;
        return 1000L;                            // bergerak cepat: realtime
    }

    /** Jarak minimum antar titik GPS (meter) dari kecepatan. */
    public static float gpsMinDistanceM(double speedKmh, boolean batterySaver, boolean smartBattery) {
        if (!smartBattery) return batterySaver ? 10f : 2f;
        if (speedKmh < 1.0) return 15f;
        if (speedKmh < 6.0) return 5f;
        return 2f;
    }

    /** Redupkan layar saat merekam (hemat baterai AMOLED). */
    public static void dimScreen(Activity activity, boolean dim) {
        if (activity == null || activity.getWindow() == null) return;
        WindowManager.LayoutParams p = activity.getWindow().getAttributes();
        p.screenBrightness = dim ? 0.08f : -1f;
        activity.getWindow().setAttributes(p);
    }
}
