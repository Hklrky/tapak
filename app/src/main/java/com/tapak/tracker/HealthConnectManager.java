package com.tapak.tracker;

import android.content.Context;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.health.connect.client.HealthConnectClient;
import androidx.health.connect.client.PermissionController;
import androidx.health.connect.client.aggregate.AggregationResult;
import androidx.health.connect.client.records.HeartRateRecord;
import androidx.health.connect.client.records.StepsRecord;
import androidx.health.connect.client.request.AggregateRequest;
import androidx.health.connect.client.request.ReadRecordsRequest;
import androidx.health.connect.client.response.ReadRecordsResponse;
import androidx.health.connect.client.time.TimeRangeFilter;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;

/**
 * v2.2.0 (fitur 16) — Sinkron Health Connect: baca langkah hari ini
 * dan detak jantung istirahat dari Health Connect (aplikasi sistem
 * Android). Semua akses lewat izin runtime Health Connect yang diminta
 * pengguna; tanpa izin, fitur diam saja (tidak crash, tidak memaksa).
 * Membutuhkan Health Connect terpasang (Android 14+ bawaan, atau dari
 * Play Store di Android 13 ke bawah).
 *
 * Catatan build: memakai androidx.health.connect:connect-client
 * 1.1.0-alpha07 (sudah ada di app/build.gradle).
 */
public class HealthConnectManager {

    public interface HealthListener {
        void onStepsToday(long steps);
        void onRestingHr(int bpm);
        void onError(String message);
    }

    private final Context appContext;
    private HealthConnectClient client;

    public HealthConnectManager(Context context) {
        this.appContext = context.getApplicationContext();
    }

    /** Status ketersediaan Health Connect di HP ini. */
    public static int availabilityStatus(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return 1; // terlalu lama
        return HealthConnectClient.getSdkStatus(context);
    }

    public static boolean isAvailable(Context context) {
        return availabilityStatus(context)
                == HealthConnectClient.SDK_AVAILABLE;
    }

    public static Set<String> requiredPermissions() {
        Set<String> perms = new HashSet<>();
        perms.add(androidx.health.connect.client.permission.HealthPermission
                .getReadPermission(StepsRecord.class));
        perms.add(androidx.health.connect.client.permission.HealthPermission
                .getReadPermission(HeartRateRecord.class));
        return perms;
    }

    /** Buat launcher permintaan izin Health Connect (dipanggil dari Activity). */
    public ActivityResultLauncher<Set<String>> createPermissionLauncher(
            androidx.activity.ComponentActivity activity,
            androidx.activity.result.ActivityResultCallback<Set<String>> callback) {
        try {
            client = HealthConnectClient.getOrCreate(appContext);
            PermissionController pc = client.getPermissionController();
            return activity.registerForActivityResult(
                    pc.createRequestPermissionResultContract(), callback);
        } catch (Exception e) {
            return null;
        }
    }

    public void readStepsToday(HealthListener listener) {
        try {
            if (client == null) client = HealthConnectClient.getOrCreate(appContext);
            Instant now = Instant.now();
            Instant start = now.truncatedTo(ChronoUnit.DAYS);
            AggregateRequest<Long> req = new AggregateRequest<>(
                    StepsRecord.COUNT_TOTAL,
                    TimeRangeFilter.between(start, now));
            ListenableFuture<AggregationResult> fut = client.aggregate(req);
            Futures.addCallback(fut, new FutureCallback<AggregationResult>() {
                @Override
                public void onSuccess(AggregationResult result) {
                    Long steps = result.get(StepsRecord.COUNT_TOTAL);
                    if (listener != null) listener.onStepsToday(steps != null ? steps : 0L);
                }

                @Override
                public void onFailure(Throwable t) {
                    if (listener != null) listener.onError(t.getMessage());
                }
            }, Executors.newSingleThreadExecutor());
        } catch (Exception e) {
            if (listener != null) listener.onError(e.getMessage());
        }
    }

    /** Detak jantung istirahat: nilai terendah 24 jam terakhir. */
    public void readRestingHr(HealthListener listener) {
        try {
            if (client == null) client = HealthConnectClient.getOrCreate(appContext);
            Instant now = Instant.now();
            ReadRecordsRequest<HeartRateRecord> req = new ReadRecordsRequest<>(
                    HeartRateRecord.class,
                    TimeRangeFilter.between(now.minus(24, ChronoUnit.HOURS), now),
                    new HashSet<>(), true, 500);
            ListenableFuture<ReadRecordsResponse<HeartRateRecord>> fut = client.readRecords(req);
            Futures.addCallback(fut, new FutureCallback<ReadRecordsResponse<HeartRateRecord>>() {
                @Override
                public void onSuccess(ReadRecordsResponse<HeartRateRecord> result) {
                    long min = Long.MAX_VALUE;
                    if (result != null && result.getRecords() != null) {
                        for (HeartRateRecord r : result.getRecords()) {
                            if (r.getSamples() != null) {
                                for (HeartRateRecord.Sample s : r.getSamples()) {
                                    if (s.getBeatsPerMinute() > 0 && s.getBeatsPerMinute() < min) {
                                        min = s.getBeatsPerMinute();
                                    }
                                }
                            }
                        }
                    }
                    if (listener != null) {
                        listener.onRestingHr(min == Long.MAX_VALUE ? 0 : (int) min);
                    }
                }

                @Override
                public void onFailure(Throwable t) {
                    if (listener != null) listener.onError(t.getMessage());
                }
            }, Executors.newSingleThreadExecutor());
        } catch (Exception e) {
            if (listener != null) listener.onError(e.getMessage());
        }
    }
}
