package com.tapak.tracker;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.core.app.ActivityCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * v2.2.0 (fitur 1) — Sensor detak jantung Bluetooth Low Energy.
 * Memindai perangkat Heart Rate Service (0x180D), terhubung ke yang
 * pertama ditemukan, lalu membaca karakteristik Heart Rate Measurement
 * (0x2A37): format uint8/uint16 + RR-interval. Tanpa dependensi baru —
 * memakai API Bluetooth bawaan Android.
 *
 * Butuh izin BLUETOOTH_SCAN + BLUETOOTH_CONNECT (Android 12+) dan lokasi
 * (Android 11 ke bawah, untuk pemindaian BLE).
 */
public class BleHeartRateManager {

    public interface HeartRateListener {
        void onHeartRate(int bpm, String deviceName);
        void onConnected(String deviceName);
        void onDisconnected();
        void onError(String message);
    }

    private static final UUID HR_SERVICE = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb");
    private static final UUID HR_MEASUREMENT = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb");
    private static final UUID CLIENT_CONFIG = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    private static final long SCAN_TIMEOUT_MS = 15_000L;

    private final Context appContext;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private HeartRateListener listener;
    private BluetoothLeScanner scanner;
    private BluetoothGatt gatt;
    private boolean scanning = false;
    private final List<Integer> recentHr = new ArrayList<>();
    private int maxHr = 0;

    public BleHeartRateManager(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public void setListener(HeartRateListener l) {
        this.listener = l;
    }

    public int getMaxHr() {
        return maxHr;
    }

    /** Rata-rata detak selama sesi (0 bila belum ada data). */
    public int getAvgHr() {
        if (recentHr.isEmpty()) return 0;
        int sum = 0;
        for (int v : recentHr) sum += v;
        return sum / recentHr.size();
    }

    public boolean isConnected() {
        return gatt != null;
    }

    public boolean hasBlePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ActivityCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_SCAN)
                    == PackageManager.PERMISSION_GRANTED
                    && ActivityCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return ActivityCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Mulai memindai sensor detak jantung terdekat. */
    public void startScan() {
        try {
            BluetoothManager bm = (BluetoothManager) appContext.getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter adapter = bm != null ? bm.getAdapter() : null;
            if (adapter == null || !adapter.isEnabled()) {
                if (listener != null) listener.onError("Bluetooth mati — aktifkan Bluetooth dulu.");
                return;
            }
            if (!hasBlePermission()) {
                if (listener != null) listener.onError("Izin Bluetooth belum diberikan.");
                return;
            }
            scanner = adapter.getBluetoothLeScanner();
            if (scanner == null) {
                if (listener != null) listener.onError("Pemindai BLE tidak tersedia di HP ini.");
                return;
            }
            scanning = true;
            try {
                scanner.startScan(scanCallback);
            } catch (SecurityException e) {
                scanning = false;
                if (listener != null) listener.onError("Izin Bluetooth ditolak: " + e.getMessage());
                return;
            }
            mainHandler.postDelayed(() -> {
                if (scanning) {
                    stopScan();
                    if (listener != null) listener.onError("Tidak ada sensor detak jantung ditemukan.");
                }
            }, SCAN_TIMEOUT_MS);
        } catch (Exception e) {
            if (listener != null) listener.onError("Gagal memindai: " + e.getMessage());
        }
    }

    public void stopScan() {
        scanning = false;
        try {
            if (scanner != null) scanner.stopScan(scanCallback);
        } catch (Exception ignored) {
        }
    }

    public void disconnect() {
        stopScan();
        try {
            if (gatt != null) {
                gatt.disconnect();
                gatt.close();
            }
        } catch (Exception ignored) {
        }
        gatt = null;
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            if (result == null || result.getDevice() == null || result.getScanRecord() == null) return;
            // Terima perangkat yang mengiklankan Heart Rate Service.
            boolean hasHr = false;
            try {
                if (result.getScanRecord().getServiceUuids() != null) {
                    for (android.os.ParcelUuid u : result.getScanRecord().getServiceUuids()) {
                        if (HR_SERVICE.equals(u.getUuid())) {
                            hasHr = true;
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {
            }
            // Bila nama mengandung "HR"/"Heart"/"Polar"/"Wahoo"/"Garmin", terima juga.
            String name = "";
            try {
                name = result.getDevice().getName();
            } catch (SecurityException ignored) {
            }
            if (name != null) {
                String n = name.toLowerCase(java.util.Locale.US);
                if (n.contains("hr") || n.contains("heart") || n.contains("polar")
                        || n.contains("wahoo") || n.contains("garmin") || n.contains("chest")) {
                    hasHr = true;
                }
            }
            if (!hasHr) return;
            stopScan();
            connect(result.getDevice());
        }

        @Override
        public void onScanFailed(int errorCode) {
            scanning = false;
            if (listener != null) listener.onError("Pemindaian gagal (kode " + errorCode + ").");
        }
    };

    private void connect(BluetoothDevice device) {
        try {
            gatt = device.connectGatt(appContext, false, gattCallback);
        } catch (SecurityException e) {
            if (listener != null) listener.onError("Izin Bluetooth ditolak saat terhubung.");
        }
    }

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @Override
        public void onConnectionStateChange(BluetoothGatt g, int status, int newState) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                try {
                    g.discoverServices();
                } catch (SecurityException ignored) {
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                gatt = null;
                if (listener != null) listener.onDisconnected();
            }
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt g, int status) {
            BluetoothGattService svc = g.getService(HR_SERVICE);
            if (svc == null) {
                if (listener != null) listener.onError("Perangkat ini bukan sensor detak jantung.");
                disconnect();
                return;
            }
            BluetoothGattCharacteristic ch = svc.getCharacteristic(HR_MEASUREMENT);
            if (ch == null) {
                if (listener != null) listener.onError("Karakteristik detak tidak ditemukan.");
                disconnect();
                return;
            }
            try {
                g.setCharacteristicNotification(ch, true);
                android.bluetooth.BluetoothGattDescriptor d = ch.getDescriptor(CLIENT_CONFIG);
                if (d != null) {
                    d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                    g.writeDescriptor(d);
                }
            } catch (SecurityException ignored) {
            }
            String name = "";
            try {
                name = g.getDevice() != null && g.getDevice().getName() != null
                        ? g.getDevice().getName() : "Sensor detak";
            } catch (SecurityException ignored) {
                name = "Sensor detak";
            }
            if (listener != null) listener.onConnected(name);
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic ch) {
            if (!HR_MEASUREMENT.equals(ch.getUuid())) return;
            int bpm = parseHeartRate(ch.getValue());
            if (bpm > 0 && bpm < 250) {
                recentHr.add(bpm);
                if (recentHr.size() > 600) recentHr.remove(0);
                if (bpm > maxHr) maxHr = bpm;
                String name = "";
                try {
                    name = g.getDevice() != null && g.getDevice().getName() != null
                            ? g.getDevice().getName() : "";
                } catch (SecurityException ignored) {
                }
                if (listener != null) listener.onHeartRate(bpm, name);
            }
        }
    };

    /** Parse Heart Rate Measurement: bit 0 = format (0: uint8, 1: uint16). */
    public static int parseHeartRate(byte[] value) {
        if (value == null || value.length < 2) return 0;
        int flags = value[0] & 0xFF;
        boolean uint16 = (flags & 0x01) != 0;
        if (uint16) {
            if (value.length < 3) return 0;
            return (value[1] & 0xFF) | ((value[2] & 0xFF) << 8);
        }
        return value[1] & 0xFF;
    }
}
