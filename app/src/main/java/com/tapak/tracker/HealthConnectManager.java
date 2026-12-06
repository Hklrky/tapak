package com.tapak.tracker;

import android.content.Context;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.health.connect.client.HealthConnectClient;
import androidx.health.connect.client.PermissionController;
import androidx.health.connect.client.aggregate.AggregationResult;
import androidx.health.connect.client.records.HeartRateRecord;
import androidx.health.connect.client.records.StepsRecord;
import androidx.health.connect.client.request.AggregateRequest;
import androidx.health.connect.client.request.ReadRecordsRequest;
import androidx.health.connect.client.response.ReadRecordsResponse;
import androidx.health.connect.client.time.TimeRangeFilter;

import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import kotlin.Result;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlin.jvm.JvmClassMappingKt;

/**
 * v2.2.0 (fitur 16) — Sinkron Health Connect: baca langkah hari ini
 * dan detak jantung istirahat dari Health Connect (aplikasi sistem
 * Android). Semua akses lewat izin runtime Health Connect yang diminta
 * pengguna; tanpa izin, fitur diam saja (tidak crash, tidak memaksa).
 * Membutuhkan Health Connect terpasang (Android 14+ bawaan, atau dari
 * Play Store di Android 13 ke bawah).
 *
 * Catatan API (connect-client 1.1.0-alpha07): aggregate() dan
 * readRecords() adalah fungsi suspend Kotlin — dari Java dipanggil
 * dengan Continuation manual. ReadRecordsRequest memakai KClass
 * (bukan Class) dan konstruktor 6 argumen; AggregateRequest tidak
 * generik; createRequestPermissionResultContract() adalah metode
 * statis PermissionController. Semuanya sudah disesuaikan setelah
 * build gagal di GitHub Actions (javac).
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
                .getReadPermission(JvmClassMappingKt.getKotlinClass(StepsRecord.class)));
        perms.add(androidx.health.connect.client.permission.HealthPermission
                .getReadPermission(JvmClassMappingKt.getKotlinClass(HeartRateRecord.class)));
        return perms;
    }

    /** Buat launcher permintaan izin Health Connect (dipanggil dari Activity). */
    public ActivityResultLauncher<Set<String>> createPermissionLauncher(
            androidx.activity.ComponentActivity activity,
            androidx.activity.result.ActivityResultCallback<Set<String>> callback) {
        try {
            client = HealthConnectClient.getOrCreate(appContext);
            return activity.registerForActivityResult(
                    PermissionController.createRequestPermissionResultContract(), callback);
        } catch (Exception e) {
            return null;
        }
    }

    /** Continuation sederhana untuk memanggil fungsi suspend dari Java. */
    private abstract static class SimpleContinuation<T> implements Continuation<T> {
        @NotNull
        @Override
        public CoroutineContext getContext() {
            return EmptyCoroutineContext.INSTANCE;
        }

        @Override
        public abstract void resumeWith(@NotNull Object result);
    }

    public void readStepsToday(HealthListener listener) {
        try {
            if (client == null) client = HealthConnectClient.getOrCreate(appContext);
            Instant now = Instant.now();
            Instant start = now.truncatedTo(ChronoUnit.DAYS);
            AggregateRequest req = new AggregateRequest(
                    new HashSet<>(Collections.singletonList(StepsRecord.COUNT_TOTAL)),
                    TimeRangeFilter.between(start, now),
                    new HashSet<>());
            client.aggregate(req, new SimpleContinuation<AggregationResult>() {
                @Override
                public void resumeWith(@NotNull Object result) {
                    if (result instanceof Result.Failure) {
                        Throwable t = ((Result.Failure) result).exception;
                        if (listener != null) {
                            listener.onError(t != null ? t.getMessage() : "gagal baca langkah");
                        }
                        return;
                    }
                    AggregationResult r = (AggregationResult) result;
                    Long steps = r != null ? r.get(StepsRecord.COUNT_TOTAL) : null;
                    if (listener != null) listener.onStepsToday(steps != null ? steps : 0L);
                }
            });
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
                    JvmClassMappingKt.getKotlinClass(HeartRateRecord.class),
                    TimeRangeFilter.between(now.minus(24, ChronoUnit.HOURS), now),
                    new HashSet<>(), true, 500, null);
            client.readRecords(req, new SimpleContinuation<ReadRecordsResponse<HeartRateRecord>>() {
                @Override
                public void resumeWith(@NotNull Object result) {
                    if (result instanceof Result.Failure) {
                        Throwable t = ((Result.Failure) result).exception;
                        if (listener != null) {
                            listener.onError(t != null ? t.getMessage() : "gagal baca detak");
                        }
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    ReadRecordsResponse<HeartRateRecord> resp =
                            (ReadRecordsResponse<HeartRateRecord>) result;
                    long min = Long.MAX_VALUE;
                    if (resp != null && resp.getRecords() != null) {
                        for (HeartRateRecord r : resp.getRecords()) {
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
            });
        } catch (Exception e) {
            if (listener != null) listener.onError(e.getMessage());
        }
    }
}
