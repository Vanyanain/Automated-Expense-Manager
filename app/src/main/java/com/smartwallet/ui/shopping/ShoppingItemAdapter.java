package com.smartwallet.ui.shopping;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.smartwallet.R;
import com.smartwallet.data.local.entity.ShoppingItemEntity;
import com.smartwallet.util.MoneyUtil;

import java.util.ArrayList;
import java.util.List;

public class ShoppingItemAdapter extends RecyclerView.Adapter<ShoppingItemAdapter.VH> {

    public interface OnToggle { void onToggle(ShoppingItemEntity item, boolean purchased); }

    private final List<ShoppingItemEntity> items = new ArrayList<>();
    private final OnToggle onToggle;

    public ShoppingItemAdapter(OnToggle onToggle) { this.onToggle = onToggle; }

    public void submit(List<ShoppingItemEntity> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_shopping_item, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ShoppingItemEntity item = items.get(position);
        h.name.setText(item.quantity > 1 ? item.name + " ×" + item.quantity : item.name);
        h.check.setOnCheckedChangeListener(null);
        h.check.setChecked(item.purchased);
        h.check.setOnCheckedChangeListener((b, isChecked) -> onToggle.onToggle(item, isChecked));
        if (item.estimatedUnitPriceMinor != null) {
            long line = item.estimatedUnitPriceMinor * Math.max(1, item.quantity);
            h.price.setText(MoneyUtil.format(line, "INR"));
        } else {
            h.price.setText("");
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final CheckBox check;
        final TextView name, price;
        VH(@NonNull View v) {
            super(v);
            check = v.findViewById(R.id.check_purchased);
            name = v.findViewById(R.id.text_name);
            price = v.findViewById(R.id.text_price);
        }
    }
}
