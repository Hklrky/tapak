package com.tapak.tracker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Grafik sederhana: batang pace per km (hijau lime, makin tinggi = makin
 * lambat) + garis profil elevasi (oranye) dari titik rute. Dipakai di dialog
 * detail aktivitas. Tanpa dependensi chart eksternal.
 */
public class PaceChartView extends View {

    private final List<Double> splitsSeconds = new ArrayList<>();
    private final List<Double> elevations = new ArrayList<>();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    // v2.2.0: profil elevasi interaktif — sentuh grafik untuk melihat
    // pace + elevasi pada kilometer itu.
    private int selectedKm = -1;

    public int getSelectedKm() {
        return selectedKm;
    }

    public PaceChartView(Context context) {
        super(context);
        init();
    }

    public PaceChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        barPaint.setColor(Color.parseColor("#A3E635"));
        linePaint.setColor(Color.parseColor("#FC4C02"));
        linePaint.setStrokeWidth(4f);
        linePaint.setStyle(Paint.Style.STROKE);
        textPaint.setColor(Color.parseColor("#94A3B8"));
        textPaint.setTextSize(28f);
        markerPaint.setColor(Color.parseColor("#FFFFFF"));
        markerPaint.setStrokeWidth(3f);
        markerPaint.setStyle(Paint.Style.STROKE);
        setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN
                    || event.getAction() == MotionEvent.ACTION_MOVE) {
                if (!splitsSeconds.isEmpty()) {
                    int idx = (int) (event.getX() / Math.max(1, getWidth())
                            * splitsSeconds.size());
                    idx = Math.max(0, Math.min(splitsSeconds.size() - 1, idx));
                    if (idx != selectedKm) {
                        selectedKm = idx;
                        invalidate();
                    }
                }
                return true;
            }
            return false;
        });
    }

    public void setData(List<Double> splits, List<ActivityModel.RoutePoint> points) {
        splitsSeconds.clear();
        if (splits != null) splitsSeconds.addAll(splits);
        elevations.clear();
        if (points != null) {
            for (ActivityModel.RoutePoint p : points) elevations.add(p.ele);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (splitsSeconds.isEmpty() && elevations.isEmpty()) {
            canvas.drawText("Belum ada data grafik", 20, h / 2f, textPaint);
            return;
        }
        // Batang pace per km.
        if (!splitsSeconds.isEmpty()) {
            double max = 1;
            for (double s : splitsSeconds) max = Math.max(max, s);
            float barW = (float) w / splitsSeconds.size();
            for (int i = 0; i < splitsSeconds.size(); i++) {
                float bh = (float) (splitsSeconds.get(i) / max) * (h * 0.55f);
                canvas.drawRect(i * barW + 6, h * 0.6f - bh, (i + 1) * barW - 6, h * 0.6f, barPaint);
            }
            canvas.drawText("Pace /km (batang)", 20, h * 0.6f + 32, textPaint);
            // Penanda titik yang disentuh + info pace/elevasi km itu.
            if (selectedKm >= 0 && selectedKm < splitsSeconds.size()) {
                float barW = (float) w / splitsSeconds.size();
                float cx = selectedKm * barW + barW / 2f;
                canvas.drawCircle(cx, h * 0.3f, 14f, markerPaint);
                long s = Math.round(splitsSeconds.get(selectedKm));
                String info = "Km " + (selectedKm + 1) + ": " + (s / 60) + "'" + String.format("%02d", s % 60) + "\"";
                if (selectedKm < elevations.size()) {
                    info += " • Elevasi " + Math.round(elevations.get(selectedKm)) + " m";
                }
                canvas.drawText(info, 20, h * 0.12f, textPaint);
            }
        }
        // Garis elevasi di bagian bawah.
        if (elevations.size() >= 2) {
            double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
            for (double e : elevations) {
                min = Math.min(min, e);
                max = Math.max(max, e);
            }
            double span = Math.max(max - min, 1.0);
            float baseY = h * 0.95f, topY = h * 0.7f;
            float prevX = 0, prevY = baseY;
            for (int i = 0; i < elevations.size(); i++) {
                float x = (float) i / (elevations.size() - 1) * w;
                float y = (float) (baseY - ((elevations.get(i) - min) / span) * (baseY - topY));
                if (i > 0) canvas.drawLine(prevX, prevY, x, y, linePaint);
                prevX = x;
                prevY = y;
            }
            canvas.drawText("Elevasi (garis oranye)", 20, h - 8, textPaint);
        }
    }
}
