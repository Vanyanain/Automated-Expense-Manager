package com.smartwallet.ui.shopping;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.smartwallet.R;
import com.smartwallet.data.model.ShoppingListSummary;

import java.util.ArrayList;
import java.util.List;

public class ShoppingListAdapter extends RecyclerView.Adapter<ShoppingListAdapter.VH> {

    public interface OnClick { void onClick(ShoppingListSummary s); }

    private final List<ShoppingListSummary> items = new ArrayList<>();
    private final OnClick onClick;

    public ShoppingListAdapter(OnClick onClick) { this.onClick = onClick; }

    public void submit(List<ShoppingListSummary> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_shopping_list, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ShoppingListSummary s = items.get(position);
        h.name.setText(s.name);
        h.count.setText(s.purchasedCount + " / " + s.itemCount + " items");
        h.itemView.setOnClickListener(v -> onClick.onClick(s));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name, count;
        VH(@NonNull View v) {
            super(v);
            name = v.findViewById(R.id.text_name);
            count = v.findViewById(R.id.text_count);
        }
    }
}
