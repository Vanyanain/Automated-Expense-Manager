package com.smartwallet.ui.goals;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.smartwallet.R;
import com.smartwallet.data.model.SavingsGoalWithProgress;
import com.smartwallet.util.MoneyUtil;

import java.util.ArrayList;
import java.util.List;

public class GoalAdapter extends RecyclerView.Adapter<GoalAdapter.VH> {

    public interface OnClick { void onClick(SavingsGoalWithProgress g); }

    private final List<SavingsGoalWithProgress> items = new ArrayList<>();
    private final OnClick onClick;

    public GoalAdapter(OnClick onClick) { this.onClick = onClick; }

    public void submit(List<SavingsGoalWithProgress> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_goal, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        SavingsGoalWithProgress g = items.get(position);
        h.name.setText(g.name);
        int pct = Math.round(g.progressFraction() * 100);
        h.progress.setProgressCompat(Math.min(100, pct), true);
        h.progressText.setText(h.itemView.getContext().getString(
                R.string.goal_progress,
                MoneyUtil.format(g.savedMinor, g.currency),
                MoneyUtil.format(g.targetAmountMinor, g.currency)));
        h.itemView.setOnClickListener(v -> onClick.onClick(g));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name, progressText;
        final LinearProgressIndicator progress;
        VH(@NonNull View v) {
            super(v);
            name = v.findViewById(R.id.text_name);
            progressText = v.findViewById(R.id.text_progress);
            progress = v.findViewById(R.id.progress);
        }
    }
}
