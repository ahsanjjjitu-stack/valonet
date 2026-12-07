package com.example.velonet.history_pack;

import android.content.Context;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.velonet.R;
import com.example.velonet.others_pack.AppPreferences;
import com.example.velonet.servers_pack.SpeedFormatter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {

    public interface OnDeleteClickListener {
        void onDeleteClick(TestHistoryItem item, int position);
    }

    private final List<TestHistoryItem> items = new ArrayList<>();
    private final OnDeleteClickListener deleteClickListener;
    private String speedUnit = AppPreferences.UNIT_MBPS;

    public HistoryAdapter(OnDeleteClickListener deleteClickListener) {
        this.deleteClickListener = deleteClickListener;
    }



    public void addItemAtTop(TestHistoryItem item, String unit) {
        if (item == null) return;
        this.speedUnit = AppPreferences.UNIT_MB_S.equals(unit)
                ? AppPreferences.UNIT_MB_S
                : AppPreferences.UNIT_MBPS;
        items.add(0, item);
        notifyItemInserted(0);
    }


    public void setItems(List<TestHistoryItem> newItems, String unit) {
        this.speedUnit = AppPreferences.UNIT_MB_S.equals(unit)
                ? AppPreferences.UNIT_MB_S
                : AppPreferences.UNIT_MBPS;
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    public void removeAt(int position) {
        if (position >= 0 && position < items.size()) {
            items.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, items.size());
        }
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        TestHistoryItem item = items.get(position);
        Context context = holder.itemView.getContext();

        boolean isMobile = item.networkType != null
                && (item.networkType.equalsIgnoreCase("Mobile Data")
                || item.networkType.toLowerCase(Locale.ROOT).contains("mobile")
                || item.networkType.toLowerCase(Locale.ROOT).contains("cellular"));

        if (isMobile) {
            holder.tvNetwork.setText("Mobile");
            holder.ivNetwork.setImageResource(R.drawable.ic_mobile);
            holder.ivNetwork.setColorFilter(ContextCompat.getColor(context, R.color.vn_cyan));
        } else {
            holder.tvNetwork.setText("Wi-Fi");
            holder.ivNetwork.setImageResource(R.drawable.ic_wifi);
            holder.ivNetwork.setColorFilter(ContextCompat.getColor(context, R.color.vn_mint));
        }

        holder.tvDate.setText(formatTimestamp(item.timestamp));

        holder.tvDownload.setText(SpeedFormatter.formatSpeed(item.downloadMbps, speedUnit));
        holder.tvDownloadUnit.setText(speedUnit);

        holder.tvUpload.setText(SpeedFormatter.formatSpeed(item.uploadMbps, speedUnit));
        holder.tvUploadUnit.setText(speedUnit);

        holder.tvPing.setText(String.format(Locale.US, "%.0f", Math.max(0.0, item.pingMs)));

        holder.btnDelete.setOnClickListener(v -> {
            int adapterPos = holder.getAdapterPosition();
            if (adapterPos != RecyclerView.NO_POSITION && deleteClickListener != null) {
                deleteClickListener.onDeleteClick(items.get(adapterPos), adapterPos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String formatTimestamp(long timestamp) {
        if (timestamp <= 0L) {
            return "";
        }
        if (DateUtils.isToday(timestamp)) {
            SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
            return "Today, " + timeFormat.format(new Date(timestamp));
        }
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault());
        return dateFormat.format(new Date(timestamp));
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivNetwork;
        final TextView tvNetwork;
        final TextView tvDate;
        final ImageButton btnDelete;
        final TextView tvDownload;
        final TextView tvDownloadUnit;
        final TextView tvUpload;
        final TextView tvUploadUnit;
        final TextView tvPing;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            ivNetwork = itemView.findViewById(R.id.ivNetwork);
            tvNetwork = itemView.findViewById(R.id.tvNetwork);
            tvDate = itemView.findViewById(R.id.tvDate);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            tvDownload = itemView.findViewById(R.id.tvDownload);
            tvDownloadUnit = itemView.findViewById(R.id.tvDownloadUnit);
            tvUpload = itemView.findViewById(R.id.tvUpload);
            tvUploadUnit = itemView.findViewById(R.id.tvUploadUnit);
            tvPing = itemView.findViewById(R.id.tvPing);
        }
    }
}
