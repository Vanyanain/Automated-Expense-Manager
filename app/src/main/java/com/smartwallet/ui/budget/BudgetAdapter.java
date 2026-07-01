package com.smartwallet.ui.budget;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.smartwallet.R;
import com.smartwallet.ui.budget.BudgetsViewModel.BudgetProgress;
import com.smartwallet.util.MoneyUtil;

import java.util.ArrayList;
import java.util.List;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.VH> {

    private final List<BudgetProgress> items = new ArrayList<>();

    public void submit(List<BudgetProgress> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_budget, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        BudgetProgress bp = items.get(position);
        String currency = bp.budget.currency;

        h.category.setText(bp.categoryName);

        long limit = bp.budget.amountMinor;
        long spent = bp.spentMinor;
        long remaining = limit - spent;

        int pct = limit > 0 ? (int) Math.min(100, (spent * 100) / limit) : 0;
        h.progress.setProgressCompat(pct, true);

        int color;
        if (spent > limit) {
            color = h.itemView.getContext().getColor(R.color.danger);
            h.status.setText(h.itemView.getContext().getString(
                    R.string.budget_over, MoneyUtil.format(-remaining, currency)));
        } else if (pct >= 90) {
            color = h.itemView.getContext().getColor(R.color.warning);
            h.status.setText(h.itemView.getContext().getString(
                    R.string.budget_remaining, MoneyUtil.format(remaining, currency)));
        } else {
            color = h.itemView.getContext().getColor(R.color.primary);
            h.status.setText(h.itemView.getContext().getString(
                    R.string.budget_remaining, MoneyUtil.format(remaining, currency)));
        }
        h.progress.setIndicatorColor(color);

        h.spentOf.setText(h.itemView.getContext().getString(
                R.string.budget_spent_of,
                MoneyUtil.format(spent, currency),
                MoneyUtil.format(limit, currency)));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView category, status, spentOf;
        final LinearProgressIndicator progress;
        VH(@NonNull View v) {
            super(v);
            category = v.findViewById(R.id.text_category);
            status = v.findViewById(R.id.text_status);
            spentOf = v.findViewById(R.id.text_spent_of);
            progress = v.findViewById(R.id.progress);
        }
    }
}
