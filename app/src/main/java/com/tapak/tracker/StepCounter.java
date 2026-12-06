package com.tapak.tracker;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/**
 * v2.2.0 (fitur 11) — Penghitung langkah + mode treadmill/indoor:
 * memakai sensor TYPE_STEP_COUNTER bawaan HP (kumulatif sejak boot).
 * Langkah sesi = nilai saat ini - nilai awal sesi. Dipakai untuk
 * estimasi jarak mode indoor (langkah x panjang langkah) dan untuk
 * menampilkan jumlah langkah selama merekam.
 */
public class StepCounter implements SensorEventListener {

    public interface StepListener {
        void onSteps(int sessionSteps);
    }

    private final SensorManager sensorManager;
    private StepListener listener;
    private float baseline = -1;
    private int sessionSteps = 0;

    public StepCounter(Context context) {
        sensorManager = (SensorManager) context.getApplicationContext()
                .getSystemService(Context.SENSOR_SERVICE);
    }

    public void setListener(StepListener l) {
        this.listener = l;
    }

    public boolean isSupported() {
        return sensorManager != null
                && sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null;
    }

    public int getSessionSteps() {
        return sessionSteps;
    }

    public void resetSession() {
        baseline = -1;
        sessionSteps = 0;
    }

    /** Estimasi jarak indoor dari langkah (panjang langkah default 0,75 m). */
    public static double estimateDistanceKm(int steps, double strideMeters) {
        if (steps <= 0) return 0;
        return (steps * strideMeters) / 1000.0;
    }

    public void start() {
        if (!isSupported()) return;
        sensorManager.registerListener(this,
                sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER),
                SensorManager.SENSOR_DELAY_NORMAL);
    }

    public void stop() {
        try {
            sensorManager.unregisterListener(this);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.values.length < 1) return;
        float total = event.values[0];
        if (baseline < 0) {
            baseline = total;
            sessionSteps = 0;
        } else {
            sessionSteps = Math.max(0, (int) (total - baseline));
        }
        if (listener != null) listener.onSteps(sessionSteps);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
