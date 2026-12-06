package com.tapak.tracker;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;

/**
 * v2.2.0 (fitur 9) — Deteksi jatuh: accelerometer mendeteksi benturan
 * keras (magnitudo > 25 m/s²) diikuti gerakan yang nyaris berhenti
 * selama 1,5 detik — pola khas orang jatuh dan tidak bergerak. Bila
 * terdeteksi, callback dipanggil dan MainActivity menampilkan dialog
 * SOS hitung mundur (bisa dibatalkan bila jatuh palsu).
 */
public class FallDetector implements SensorEventListener {

    public interface FallListener {
        void onFallDetected();
    }

    private static final float IMPACT_THRESHOLD = 25.0f; // m/s^2
    private static final float STILL_THRESHOLD = 2.0f;
    private static final long STILL_WINDOW_MS = 1500L;

    private final SensorManager sensorManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private FallListener listener;
    private boolean active = false;
    private boolean impactSeen = false;
    private long impactTimeMs = 0;
    private float lastMagnitude = 9.8f;

    private final Runnable stillCheck = () -> {
        if (impactSeen && Math.abs(lastMagnitude - 9.8f) < STILL_THRESHOLD) {
            if (listener != null) listener.onFallDetected();
        }
        impactSeen = false;
    };

    public FallDetector(Context context) {
        sensorManager = (SensorManager) context.getApplicationContext()
                .getSystemService(Context.SENSOR_SERVICE);
    }

    public void setListener(FallListener l) {
        this.listener = l;
    }

    public boolean isSupported() {
        return sensorManager != null
                && sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null;
    }

    public void start() {
        if (!isSupported() || active) return;
        active = true;
        sensorManager.registerListener(this,
                sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),
                SensorManager.SENSOR_DELAY_NORMAL);
    }

    public void stop() {
        active = false;
        impactSeen = false;
        handler.removeCallbacks(stillCheck);
        try {
            sensorManager.unregisterListener(this);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!active || event.values.length < 3) return;
        float x = event.values[0], y = event.values[1], z = event.values[2];
        float mag = (float) Math.sqrt(x * x + y * y + z * z);
        lastMagnitude = mag;
        if (!impactSeen && mag > IMPACT_THRESHOLD) {
            impactSeen = true;
            impactTimeMs = System.currentTimeMillis();
            handler.postDelayed(stillCheck, STILL_WINDOW_MS);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
