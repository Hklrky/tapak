package com.tapak.tracker;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adapter riwayat — perbaikan bug:
 * - getItemCount() NPE bila list null; sekarang aman (list tidak pernah null).
 * - holder.getAdapterPosition() bisa NO_POSITION (-1) -> IndexOutOfBounds di
 *   listener MainActivity; sekarang dicek sebelum memanggil listener.
 * - Mendukung filter/pencarian + filter olahraga (fitur #19).
 * - Menampilkan catatan, foto, dan split ringkas bila ada.
 */
public class ActivityAdapter extends RecyclerView.Adapter<ActivityAdapter.ViewHolder> {

    private final List<ActivityModel> fullList;
    private final List<ActivityModel> shownList = new ArrayList<>();
    private final OnActivityActionListener listener;
    private String query = "";
    private String sportFilter = ""; // "" = semua, atau "Lari"/"Gowes"/"Jalan"
    // v2.1.0: animasi masuk item riwayat (hanya sekali per posisi).
    private int lastAnimatedPosition = -1;

    public interface OnActivityActionListener {
        void onKudosClick(int position);

        void onDownloadClick(int position);

        void onDeleteClick(int position);

        void onShareClick(int position);

        void onItemClick(int position);
    }

    public ActivityAdapter(List<ActivityModel> list, OnActivityActionListener listener) {
        this.fullList = list != null ? list : new ArrayList<>();
        this.listener = listener;
        applyFilter();
    }

    /** Panggil setelah fullList berubah dari luar (tambah/hapus). */
    public void refresh() {
        applyFilter();
        notifyDataSetChanged();
    }

    public void setQuery(String q) {
        query = q != null ? q.trim().toLowerCase(Locale.getDefault()) : "";
        applyFilter();
        notifyDataSetChanged();
    }

    public void setSportFilter(String sport) {
        sportFilter = sport != null ? sport : "";
        applyFilter();
        notifyDataSetChanged();
    }

    /** Item yang sedang ditampilkan (sesudah filter) — dipakai MainActivity. */
    public ActivityModel getShownItem(int shownPosition) {
        if (shownPosition < 0 || shownPosition >= shownList.size()) return null;
        return shownList.get(shownPosition);
    }

    private void applyFilter() {
        shownList.clear();
        for (ActivityModel a : fullList) {
            if (a == null) continue;
            if (!sportFilter.isEmpty() && !sportFilter.equals(a.sportType)) continue;
            if (!query.isEmpty()) {
                String hay = ((a.title != null ? a.title : "") + " "
                        + (a.sportType != null ? a.sportType : "") + " "
                        + (a.date != null ? a.date : "") + " "
                        + a.safeNote()).toLowerCase(Locale.getDefault());
                if (!hay.contains(query)) continue;
            }
            shownList.add(a);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_activity, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        // v2.1.0: item riwayat masuk dengan fade + naik halus (sekali per posisi).
        if (position > lastAnimatedPosition) {
            lastAnimatedPosition = position;
            holder.itemView.setAlpha(0f);
            holder.itemView.setTranslationY(24f);
            holder.itemView.animate().alpha(1f).translationY(0f).setDuration(320)
                    .setStartDelay(Math.min(position * 40L, 240L)).start();
        }
        ActivityModel item = shownList.get(position);
        holder.tvTitle.setText(item.title != null ? item.title : "Aktivitas");
        holder.tvDate.setText(item.date != null ? item.date : "");
        holder.tvBadge.setText("Kategori: " + (item.sportType != null ? item.sportType : "-")
                + " • " + item.calories + " kkal");
        holder.tvDistance.setText(String.format(Locale.US, "%.2f km", item.distanceKm));
        holder.tvPace.setText(item.paceStr != null ? item.paceStr : "0'00\"");
        holder.tvDuration.setText(item.durationStr != null ? item.durationStr : "00:00:00");
        holder.btnKudos.setText("👍 Kudos (" + item.kudosCount + ")");
        String extra = "";
        if (!item.safeNote().isEmpty()) extra += "📝 " + item.safeNote();
        if (item.hasPhoto()) extra += (extra.isEmpty() ? "" : "  •  ") + "📷 Foto";
        if (!item.safeSplits().isEmpty()) {
            extra += (extra.isEmpty() ? "" : "  •  ") + "⏱ " + item.safeSplits().size() + " split/km";
        }
        holder.tvExtra.setText(extra);
        holder.tvExtra.setVisibility(extra.isEmpty() ? View.GONE : View.VISIBLE);

        holder.btnKudos.setOnClickListener(v -> safeClick(holder, listener::onKudosClick));
        holder.btnDownload.setOnClickListener(v -> safeClick(holder, listener::onDownloadClick));
        holder.btnDelete.setOnClickListener(v -> safeClick(holder, listener::onDeleteClick));
        holder.btnShare.setOnClickListener(v -> safeClick(holder, listener::onShareClick));
        holder.itemView.setOnClickListener(v -> safeClick(holder, listener::onItemClick));
    }

    private void safeClick(ViewHolder holder, java.util.function.IntConsumer action) {
        int pos = holder.getBindingAdapterPosition();
        if (pos == RecyclerView.NO_POSITION || pos < 0 || pos >= shownList.size()) return;
        if (listener != null) action.accept(pos);
    }

    @Override
    public int getItemCount() {
        return shownList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDate, tvBadge, tvDistance, tvPace, tvDuration, tvExtra;
        Button btnKudos, btnDownload, btnDelete, btnShare;

        ViewHolder(View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvItemTitle);
            tvDate = v.findViewById(R.id.tvItemDate);
            tvBadge = v.findViewById(R.id.tvItemSportBadge);
            tvDistance = v.findViewById(R.id.tvItemDistance);
            tvPace = v.findViewById(R.id.tvItemPace);
            tvDuration = v.findViewById(R.id.tvItemDuration);
            tvExtra = v.findViewById(R.id.tvItemExtra);
            btnKudos = v.findViewById(R.id.btnKudos);
            btnDownload = v.findViewById(R.id.btnDownload);
            btnDelete = v.findViewById(R.id.btnDelete);
            btnShare = v.findViewById(R.id.btnShare);
        }
    }
}
