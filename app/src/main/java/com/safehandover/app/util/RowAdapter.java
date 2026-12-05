package com.safehandover.app.util;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.safehandover.app.R;

import java.util.List;

public class RowAdapter extends RecyclerView.Adapter<RowAdapter.VH> {

    public interface Click { void onClick(Row r); }

    private final List<Row> rows;
    private final Click click;

    public RowAdapter(List<Row> rows, Click click) {
        this.rows = rows;
        this.click = click;
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int type) {
        return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_row, p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int i) {
        Row r = rows.get(i);
        h.title.setText(r.title);
        h.sub.setText(r.subtitle);
        h.sub.setVisibility(r.subtitle == null || r.subtitle.isEmpty() ? View.GONE : View.VISIBLE);
        if (r.status == null || r.status.isEmpty()) {
            h.status.setVisibility(View.GONE);
        } else {
            h.status.setVisibility(View.VISIBLE);
            h.status.setText(r.status);
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(48f);
            g.setColor(C.statusColor(r.status));
            h.status.setBackground(g);
        }
        h.itemView.setOnClickListener(v -> { if (click != null) click.onClick(r); });
    }

    @Override public int getItemCount() { return rows.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title, sub, status;
        VH(@NonNull View v) {
            super(v);
            title = v.findViewById(R.id.tvRowTitle);
            sub = v.findViewById(R.id.tvRowSub);
            status = v.findViewById(R.id.tvRowStatus);
        }
    }
}
