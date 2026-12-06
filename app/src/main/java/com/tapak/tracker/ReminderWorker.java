package com.tapak.tracker;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.Calendar;
import java.util.concurrent.TimeUnit;

/** Pengingat olahraga harian (WorkManager, tiap 24 jam). */
public class ReminderWorker extends Worker {

    public static final String WORK_NAME = "tapak_daily_reminder";

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        SettingsManager settings = new SettingsManager(ctx);
        if (!settings.reminderEnabled()) return Result.success();
        // Jangan ganggu bila hari ini sudah olahraga.
        ActivityStore store = new ActivityStore(ctx);
        double todayKm = StatsCalculator.todayTotalKm(store.load());
        if (todayKm > 0) return Result.success();

        // v2.2.0: pengingat cerdas — bila hujan, sarankan olahraga dalam
        // ruangan / treadmill, bukan memaksa keluar. Cuaca diambil bila
        // ada lokasi terakhir; bila gagal, pakai pesan standar.
        final String[] message = {"Kamu belum olahraga hari ini. Target harianmu "
                + settings.dailyGoalKm() + " km — yuk mulai di TAPAK."};
        try {
            android.location.LocationManager lm = (android.location.LocationManager)
                    ctx.getSystemService(Context.LOCATION_SERVICE);
            android.location.Location loc = null;
            if (lm != null) {
                try {
                    loc = lm.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER);
                    if (loc == null) {
                        loc = lm.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER);
                    }
                } catch (SecurityException ignored) {
                }
            }
            if (loc != null) {
                WeatherManager.fetch(loc.getLatitude(), loc.getLongitude(), new WeatherManager.WeatherListener() {
                    @Override
                    public void onWeather(WeatherManager.Weather w) {
                        if (w.isRaining()) {
                            message[0] = "Hujan di luar (" + w.description + ", " + (int) w.tempC
                                    + "°C). Coba mode treadmill / indoor di TAPAK hari ini.";
                        }
                    }

                    @Override
                    public void onError(String msg) {
                    }
                });
                // Beri waktu singkat untuk fetch cuaca (maks 2 dtk).
                Thread.sleep(1500);
            }
        } catch (Exception ignored) {
        }

        UpdateNotificationHelper.createChannels(ctx);
        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(ctx, 5, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx,
                UpdateNotificationHelper.CHANNEL_REMINDER)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("Saatnya bergerak! 🏃")
                .setContentText(message[0])
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        try {
            NotificationManagerCompat.from(ctx).notify(UpdateNotificationHelper.NOTIF_REMINDER_ID, b.build());
        } catch (SecurityException ignored) {
        }
        return Result.success();
    }

    /** Jadwalkan pengingat harian pada jam yang dipilih pengguna. */
    public static void schedule(Context context) {
        try {
            SettingsManager s = new SettingsManager(context);
            Calendar now = Calendar.getInstance();
            Calendar target = Calendar.getInstance();
            target.set(Calendar.HOUR_OF_DAY, s.reminderHour());
            target.set(Calendar.MINUTE, 0);
            target.set(Calendar.SECOND, 0);
            if (!target.after(now)) target.add(Calendar.DAY_OF_YEAR, 1);
            long delayMs = target.getTimeInMillis() - now.getTimeInMillis();
            PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(
                    ReminderWorker.class, 24, TimeUnit.HOURS)
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .addTag("tapak-reminder")
                    .build();
            WorkManager.getInstance(context.getApplicationContext())
                    .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.REPLACE, req);
        } catch (Exception ignored) {
        }
    }

    public static void cancel(Context context) {
        try {
            WorkManager.getInstance(context.getApplicationContext()).cancelUniqueWork(WORK_NAME);
        } catch (Exception ignored) {
        }
    }
}
