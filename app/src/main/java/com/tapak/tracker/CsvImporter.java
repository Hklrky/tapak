package com.tapak.tracker;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.2.0 (fitur 18) — Impor riwayat dari CSV (format yang sama dengan
 * ekspor CSV TAPAK: id,title,sport,date,distance_km,duration,pace,
 * calories). Dipakai untuk memindahkan riwayat dari HP lama / spreadsheet.
 */
public final class CsvImporter {

    private CsvImporter() {
    }

    /** Parse CSV ekspor TAPAK menjadi daftar aktivitas (tanpa rute). */
    public static List<ActivityModel> importCsv(String csv) {
        List<ActivityModel> out = new ArrayList<>();
        if (csv == null || csv.trim().isEmpty()) return out;
        String[] lines = csv.split("\n");
        for (int i = 1; i < lines.length; i++) { // lewati header
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            List<String> cells = parseLine(line);
            if (cells.size() < 8) continue;
            try {
                String id = cells.get(0);
                String title = cells.get(1);
                String sport = cells.get(2);
                String date = cells.get(3);
                double km = Double.parseDouble(cells.get(4).replace(",", "."));
                String duration = cells.get(5);
                String pace = cells.get(6);
                int calories = (int) Double.parseDouble(cells.get(7));
                ActivityModel a = new ActivityModel(id, title, sport, date,
                        System.currentTimeMillis(), km, duration, pace, calories,
                        new ArrayList<>());
                out.add(a);
            } catch (Exception ignored) {
                // Baris rusak dilewati — sisanya tetap diimpor.
            }
        }
        return out;
    }

    /** Parse satu baris CSV dengan dukungan tanda kutip ganda. */
    private static List<String> parseLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                cells.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        cells.add(cur.toString());
        return cells;
    }
}
