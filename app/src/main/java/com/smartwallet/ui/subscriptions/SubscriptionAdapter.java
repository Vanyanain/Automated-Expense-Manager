package com.smartwallet.ui.subscriptions;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.smartwallet.R;
import com.smartwallet.data.local.entity.RecurringRuleEntity;
import com.smartwallet.util.MoneyUtil;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SubscriptionAdapter extends RecyclerView.Adapter<SubscriptionAdapter.VH> {

    private final List<RecurringRuleEntity> items = new ArrayList<>();
    private final SimpleDateFormat df = new SimpleDateFormat("d MMM", Locale.getDefault());

    public void submit(List<RecurringRuleEntity> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_subscription, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        RecurringRuleEntity r = items.get(position);
        h.name.setText(r.merchantName);
        h.next.setText(h.itemView.getContext().getString(
                R.string.next_due, df.format(new Date(r.nextDueDate))));
        h.amount.setText(MoneyUtil.format(r.amountMinor, r.currency));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name, next, amount;
        VH(@NonNull View v) {
            super(v);
            name = v.findViewById(R.id.text_name);
            next = v.findViewById(R.id.text_next);
            amount = v.findViewById(R.id.text_amount);
        }
    }
}
