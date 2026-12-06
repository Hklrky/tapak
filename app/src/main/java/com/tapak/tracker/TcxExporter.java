package com.tapak.tracker;

import java.util.List;
import java.util.Locale;

/**
 * v2.2.0 (fitur 17) — Ekspor TCX (Training Center XML), format yang
 * diterima Strava / Garmin Connect saat mengunggah aktivitas. Berisi
 * lap per km, trek GPS, kalori, dan detak jantung bila ada.
 */
public final class TcxExporter {

    private TcxExporter() {
    }

    public static String exportTcx(ActivityModel item) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<TrainingCenterDatabase xmlns=\"http://www.garmin.com/xmlschemas/TrainingCenterDatabase/v2\">\n");
        sb.append("  <Activities>\n    <Activity Sport=\"");
        String sport = "Lari".equals(item.sportType) ? "Running"
                : ("Gowes".equals(item.sportType) ? "Biking" : "Other");
        sb.append(sport).append("\">\n");
        sb.append("      <Id>").append(escapeXml(item.date)).append("</Id>\n");
        sb.append("      <Lap StartTime=\"").append(escapeXml(item.date)).append("\">\n");
        sb.append("        <TotalTimeSeconds>").append(item.durationSeconds()).append("</TotalTimeSeconds>\n");
        sb.append("        <DistanceMeters>").append(String.format(Locale.US, "%.1f", item.distanceKm * 1000)).append("</DistanceMeters>\n");
        sb.append("        <Calories>").append(item.calories).append("</Calories>\n");
        if (item.avgHr > 0) {
            sb.append("        <AverageHeartRateBpm><Value>").append((int) item.avgHr).append("</Value></AverageHeartRateBpm>\n");
        }
        if (item.maxHr > 0) {
            sb.append("        <MaximumHeartRateBpm><Value>").append(item.maxHr).append("</Value></MaximumHeartRateBpm>\n");
        }
        sb.append("        <Intensity>Active</Intensity>\n");
        sb.append("        <TriggerMethod>Manual</TriggerMethod>\n");
        if (item.safeRoutePoints().size() >= 2) {
            sb.append("        <Track>\n");
            long baseMs = item.timestampMs > 0 ? item.timestampMs : System.currentTimeMillis();
            List<ActivityModel.RoutePoint> pts = item.safeRoutePoints();
            for (int i = 0; i < pts.size(); i++) {
                ActivityModel.RoutePoint p = pts.get(i);
                sb.append("          <Trackpoint>\n");
                sb.append("            <Time>").append(new java.text.SimpleDateFormat(
                        "yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                        .format(new java.util.Date(baseMs + i * 1000L))).append("</Time>\n");
                sb.append("            <Position><LatitudeDegrees>").append(p.lat)
                        .append("</LatitudeDegrees><LongitudeDegrees>").append(p.lon)
                        .append("</LongitudeDegrees></Position>\n");
                if (p.ele != 0) {
                    sb.append("            <AltitudeMeters>").append(p.ele).append("</AltitudeMeters>\n");
                }
                sb.append("          </Trackpoint>\n");
            }
            sb.append("        </Track>\n");
        }
        sb.append("      </Lap>\n");
        sb.append("      <Notes>").append(escapeXml(item.safeNote())).append("</Notes>\n");
        sb.append("    </Activity>\n  </Activities>\n</TrainingCenterDatabase>\n");
        return sb.toString();
    }

    private static String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
