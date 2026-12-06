package com.tapak.tracker;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.util.List;
import java.util.Locale;

/** Widget home: total minggu ini, streak harian, target mingguan. */
public class TapakWidget extends AppWidgetProvider {

    public static void updateAll(Context context) {
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new android.content.ComponentName(context, TapakWidget.class));
            if (ids == null || ids.length == 0) return;
            ActivityStore store = new ActivityStore(context);
            List<ActivityModel> list = store.load();
            double weekKm = StatsCalculator.weeklyTotalKm(list);
            int streak = StatsCalculator.dailyStreak(list);
            double todayKm = StatsCalculator.todayTotalKm(list);
            double goal = 20.0;
            String last = list.isEmpty() ? "Belum ada aktivitas"
                    : (list.get(0).title != null ? list.get(0).title : "Aktivitas terakhir");
            String text = String.format(Locale.US,
                    "Minggu ini: %.2f / %.0f km\nHari ini: %.2f km • 🔥 Streak: %d hari\nTerakhir: %s • %d aktivitas",
                    weekKm, goal, todayKm, streak, last, list.size());
            Intent open = new Intent(context, MainActivity.class);
            PendingIntent pi = PendingIntent.getActivity(context, 6, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            for (int id : ids) {
                RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_tapak);
                views.setTextViewText(R.id.tvWidgetText, text);
                views.setOnClickPendingIntent(R.id.widgetRoot, pi);
                mgr.updateAppWidget(id, views);
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        updateAll(context);
    }
}
