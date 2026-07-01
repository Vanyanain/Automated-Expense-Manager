package com.smartwallet.ui.drafts;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.smartwallet.R;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.util.MoneyUtil;

import java.util.ArrayList;
import java.util.List;

public class DraftAdapter extends RecyclerView.Adapter<DraftAdapter.VH> {

    public interface Actions {
        void onConfirm(ExpenseEntity e);
        void onDiscard(ExpenseEntity e);
    }

    private final List<ExpenseEntity> items = new ArrayList<>();
    private final Actions actions;

    public DraftAdapter(Actions actions) { this.actions = actions; }

    public void submit(List<ExpenseEntity> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_draft, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ExpenseEntity e = items.get(position);
        h.merchant.setText(e.merchantName);
        h.source.setText("From " + (e.source != null ? e.source : "import"));
        h.amount.setText(MoneyUtil.format(e.amountMinor, e.currency));
        h.confirm.setOnClickListener(v -> actions.onConfirm(e));
        h.discard.setOnClickListener(v -> actions.onDiscard(e));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView merchant, source, amount;
        final MaterialButton confirm, discard;
        VH(@NonNull View v) {
            super(v);
            merchant = v.findViewById(R.id.text_merchant);
            source = v.findViewById(R.id.text_source);
            amount = v.findViewById(R.id.text_amount);
            confirm = v.findViewById(R.id.button_confirm);
            discard = v.findViewById(R.id.button_discard);
        }
    }
}
