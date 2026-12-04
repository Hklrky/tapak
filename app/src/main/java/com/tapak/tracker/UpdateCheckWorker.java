package com.tapak.tracker;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.concurrent.TimeUnit;

/**
 * WorkManager: cek update tiap 6 jam di background, walau aplikasi ditutup.
 * Ini yang membuat notifikasi update "global" — bukan FCM (lihat UpdateChecker).
 */
public class UpdateCheckWorker extends Worker {

    public static final String WORK_NAME = "tapak_update_check";

    public UpdateCheckWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            new UpdateChecker(getApplicationContext()).checkAndNotify();
            return Result.success();
        } catch (Exception e) {
            return Result.retry();
        }
    }

    /** Jadwalkan sekali (idempotent — bila sudah ada, dipertahankan). */
    public static void schedule(Context context) {
        try {
            PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(
                    UpdateCheckWorker.class, 6, TimeUnit.HOURS)
                    .addTag("tapak-update")
                    .build();
            WorkManager.getInstance(context.getApplicationContext())
                    .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req);
        } catch (Exception ignored) {
        }
    }
}
