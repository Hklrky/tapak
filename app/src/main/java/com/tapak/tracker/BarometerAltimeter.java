package com.tapak.tracker;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/**
 * v2.2.0 (fitur 31) — Altimeter barometer: memakai sensor tekanan
 * udara HP untuk mengukur ketinggian lebih stabil daripada GPS (yang
 * berisik). Dikalibrasi sekali di awal sesi memakai ketinggian GPS,
 * lalu tekanan acuan (QNH) dipakai untuk menghitung ketinggian.
 */
public class BarometerAltimeter implements SensorEventListener {

    public interface AltitudeListener {
        void onAltitude(double altitudeM);
    }

    private final SensorManager sensorManager;
    private AltitudeListener listener;
    private float seaLevelPressureHpa = 1013.25f;
    private boolean calibrated = false;
    private double lastAltitudeM = 0;

    public BarometerAltimeter(Context context) {
        sensorManager = (SensorManager) context.getApplicationContext()
                .getSystemService(Context.SENSOR_SERVICE);
    }

    public void setListener(AltitudeListener l) {
        this.listener = l;
    }

    public boolean isSupported() {
        return sensorManager != null
                && sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE) != null;
    }

    /** Kalibrasi: ketinggian GPS saat ini -> hitung tekanan acuan. */
    public void calibrate(double gpsAltitudeM, float currentPressureHpa) {
        // h = 44330 * (1 - (p/p0)^(1/5.255))  =>  p0 = p / (1 - h/44330)^5.255
        double ratio = 1.0 - (gpsAltitudeM / 44330.0);
        if (ratio > 0.1) {
            seaLevelPressureHpa = (float) (currentPressureHpa / Math.pow(ratio, 5.255));
            calibrated = true;
        }
    }

    public boolean isCalibrated() {
        return calibrated;
    }

    public double getLastAltitudeM() {
        return lastAltitudeM;
    }

    public void start() {
        if (!isSupported()) return;
        sensorManager.registerListener(this,
                sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE),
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
        float pressure = event.values[0];
        if (!calibrated) {
            // Tanpa kalibrasi, pakai tekanan standar — tetap berguna relatif.
            lastAltitudeM = SensorManager.getAltitude(seaLevelPressureHpa, pressure);
        } else {
            lastAltitudeM = SensorManager.getAltitude(seaLevelPressureHpa, pressure);
        }
        if (listener != null) listener.onAltitude(lastAltitudeM);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
