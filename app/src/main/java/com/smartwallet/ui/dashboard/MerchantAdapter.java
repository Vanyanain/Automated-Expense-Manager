package com.smartwallet.ui.dashboard;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.smartwallet.R;
import com.smartwallet.data.model.MerchantTotal;
import com.smartwallet.util.MoneyUtil;

import java.util.ArrayList;
import java.util.List;

public class MerchantAdapter extends RecyclerView.Adapter<MerchantAdapter.VH> {

    private final List<MerchantTotal> items = new ArrayList<>();
    private String currency = "INR";

    public void submit(List<MerchantTotal> data, String currency) {
        this.currency = currency;
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_merchant, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        MerchantTotal m = items.get(position);
        h.rank.setText(String.valueOf(position + 1));
        h.merchant.setText(m.merchantName);
        h.amount.setText(MoneyUtil.format(m.totalMinor, currency));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView rank, merchant, amount;
        VH(@NonNull View v) {
            super(v);
            rank = v.findViewById(R.id.text_rank);
            merchant = v.findViewById(R.id.text_merchant);
            amount = v.findViewById(R.id.text_amount);
        }
    }
}
