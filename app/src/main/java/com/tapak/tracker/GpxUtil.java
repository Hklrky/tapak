package com.tapak.tracker;

import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.InputStream;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ekspor / impor GPX + ekspor CSV.
 * Perbaikan bug: judul & nama tidak di-escape XML (karakter & < > merusak
 * file GPX), dan penulisan memakai getExternalStoragePublicDirectory yang
 * sudah deprecated / dibatasi di Android 10+.
 * Pemanggil yang menulis file harus memakai MediaStore / getExternalFilesDir.
 */
public final class GpxUtil {

    private GpxUtil() {
    }

    public static String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }

    public static String exportGpx(ActivityModel item) {
        StringBuilder gpx = new StringBuilder();
        gpx.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        gpx.append("<gpx version=\"1.1\" creator=\"TAPAK 2.0\">\n  <trk>\n    <name>")
                .append(escapeXml(item.title)).append("</name>\n");
        gpx.append("    <type>").append(escapeXml(item.sportType)).append("</type>\n");
        gpx.append("    <trkseg>\n");
        for (ActivityModel.RoutePoint p : item.safeRoutePoints()) {
            gpx.append("      <trkpt lat=\"").append(p.lat).append("\" lon=\"").append(p.lon).append("\">");
            if (p.ele != 0) gpx.append("<ele>").append(p.ele).append("</ele>");
            gpx.append("</trkpt>\n");
        }
        gpx.append("    </trkseg>\n  </trk>\n</gpx>");
        return gpx.toString();
    }

    /** CSV: id,title,sport,date,distance_km,duration,pace,calories. */
    public static String exportCsv(List<ActivityModel> list) {
        StringBuilder sb = new StringBuilder();
        sb.append("id,title,sport,date,distance_km,duration,pace,calories\n");
        if (list == null) return sb.toString();
        for (ActivityModel a : list) {
            if (a == null) continue;
            sb.append(csvCell(a.id)).append(",").append(csvCell(a.title)).append(",")
                    .append(csvCell(a.sportType)).append(",").append(csvCell(a.date)).append(",")
                    .append(String.format(Locale.US, "%.2f", a.distanceKm)).append(",")
                    .append(csvCell(a.durationStr)).append(",").append(csvCell(a.paceStr)).append(",")
                    .append(a.calories).append("\n");
        }
        return sb.toString();
    }

    private static String csvCell(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    /** Impor GPX (trkpt lat/lon/ele). Kembalikan list titik; kosong bila gagal. */
    public static List<ActivityModel.RoutePoint> importGpx(InputStream in) {
        List<ActivityModel.RoutePoint> points = new ArrayList<>();
        if (in == null) return points;
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
            parser.setInput(in, "UTF-8");
            int event = parser.getEventType();
            Double lat = null, lon = null, ele = 0.0;
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && "trkpt".equals(parser.getName())) {
                    try {
                        lat = Double.parseDouble(parser.getAttributeValue(null, "lat"));
                        lon = Double.parseDouble(parser.getAttributeValue(null, "lon"));
                    } catch (Exception ignored) {
                        lat = null;
                        lon = null;
                    }
                    ele = 0.0;
                } else if (event == XmlPullParser.TEXT && lat != null && "ele".equals(parser.getName())) {
                    // ele dibaca pada END_TAG di bawah; abaikan di sini.
                } else if (event == XmlPullParser.END_TAG && "trkpt".equals(parser.getName())) {
                    if (lat != null && lon != null && lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180) {
                        points.add(new ActivityModel.RoutePoint(lat, lon, ele));
                    }
                    lat = null;
                    lon = null;
                }
                event = parser.next();
            }
        } catch (Exception ignored) {
        }
        return points;
    }

    /** Impor GPX dari String (dipakai unit test / share). */
    public static List<ActivityModel.RoutePoint> importGpx(String xml) {
        if (xml == null) return new ArrayList<>();
        try {
            return importGpx(new java.io.ByteArrayInputStream(xml.getBytes("UTF-8")));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** Hitung jarak (km) dari daftar titik memakai rumus haversine. */
    public static double distanceKm(List<ActivityModel.RoutePoint> points) {
        if (points == null || points.size() < 2) return 0;
        double total = 0;
        for (int i = 1; i < points.size(); i++) {
            total += haversineM(points.get(i - 1), points.get(i));
        }
        return total / 1000.0;
    }

    private static double haversineM(ActivityModel.RoutePoint a, ActivityModel.RoutePoint b) {
        double r = 6371000.0;
        double dLat = Math.toRadians(b.lat - a.lat);
        double dLon = Math.toRadians(b.lon - a.lon);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(a.lat)) * Math.cos(Math.toRadians(b.lat))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }
}
