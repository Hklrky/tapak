package com.tapak.tracker;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/**
 * v2.2.0 (fitur 32) — Kompas: memakai sensor rotation vector untuk
 * arah hadap (azimuth 0–360°). Ditampilkan di layar rekam sebagai
 * derajat + arah mata angin (U/TL/T/…). Tanpa magnetometer mentah —
 * rotation vector sudah menggabungkan akselerometer + giroskop +
 * magnetometer bila tersedia.
 */
public class CompassManager implements SensorEventListener {

    public interface HeadingListener {
        void onHeading(float degrees);
    }

    private final SensorManager sensorManager;
    private HeadingListener listener;
    private float lastHeading = -1;

    public CompassManager(Context context) {
        sensorManager = (SensorManager) context.getApplicationContext()
                .getSystemService(Context.SENSOR_SERVICE);
    }

    public void setListener(HeadingListener l) {
        this.listener = l;
    }

    public boolean isSupported() {
        return sensorManager != null
                && sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null;
    }

    public float getLastHeading() {
        return lastHeading;
    }

    /** "U", "TL", "T", "TG", "S", "BD", "B", "BL" dari derajat. */
    public static String directionName(float degrees) {
        String[] dirs = {"U", "TL", "T", "TG", "S", "BD", "B", "BL"};
        int idx = Math.round(((degrees % 360) + 360) % 360 / 45f) % 8;
        return dirs[idx];
    }

    public void start() {
        if (!isSupported()) return;
        sensorManager.registerListener(this,
                sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR),
                SensorManager.SENSOR_DELAY_UI);
    }

    public void stop() {
        try {
            sensorManager.unregisterListener(this);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.values.length < 3) return;
        float[] rotMatrix = new float[9];
        float[] orientation = new float[3];
        try {
            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values);
            SensorManager.getOrientation(rotMatrix, orientation);
        } catch (Exception ignored) {
            return;
        }
        float azimuth = (float) Math.toDegrees(orientation[0]);
        if (azimuth < 0) azimuth += 360f;
        // Saring perubahan kecil supaya angka tidak berkedip.
        if (lastHeading < 0 || Math.abs(azimuth - lastHeading) > 2f) {
            lastHeading = azimuth;
            if (listener != null) listener.onHeading(azimuth);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
