package com.smartwallet.ui.expenses;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.smartwallet.R;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.ui.common.CategoryColors;
import com.smartwallet.util.MoneyUtil;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

public class ExpensesAdapter extends ListAdapter<ExpenseEntity, ExpensesAdapter.VH> {

    public interface OnClick { void onClick(ExpenseEntity e); }

    private final OnClick onClick;
    private Map<Long, String> categoryNames = new java.util.HashMap<>();
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("d MMM", Locale.getDefault());

    public ExpensesAdapter(OnClick onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    public void setCategoryNames(Map<Long, String> names) {
        this.categoryNames = names != null ? names : new java.util.HashMap<>();
        notifyDataSetChanged();
    }

    private static final DiffUtil.ItemCallback<ExpenseEntity> DIFF =
        new DiffUtil.ItemCallback<ExpenseEntity>() {
            @Override public boolean areItemsTheSame(@NonNull ExpenseEntity a, @NonNull ExpenseEntity b) {
                return a.id.equals(b.id);
            }
            @Override public boolean areContentsTheSame(@NonNull ExpenseEntity a, @NonNull ExpenseEntity b) {
                return a.amountMinor == b.amountMinor
                        && a.merchantName.equals(b.merchantName)
                        && a.date == b.date
                        && a.updatedAt == b.updatedAt;
            }
        };

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ExpenseEntity e = getItem(position);
        h.merchant.setText(e.merchantName.isEmpty() ? "(no name)" : e.merchantName);

        String catName = e.categoryId == null ? "Other"
                : categoryNames.getOrDefault(e.categoryId, "Other");
        h.categoryDate.setText(catName + " · " + dateFmt.format(new Date(e.date)));

        String formatted = MoneyUtil.format(e.amountMinor, e.currency);
        h.amount.setText(e.isIncome ? "+" + formatted : formatted);
        h.amount.setTextColor(h.itemView.getContext().getColor(
                e.isIncome ? R.color.income : R.color.on_surface));

        // Icon badge: category icon on a soft tint of its color.
        int color = CategoryColors.forName(catName);
        h.badgeBg.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                (color & 0x00FFFFFF) | 0x22000000)); // ~13% alpha wash
        h.icon.setImageResource(com.smartwallet.ui.common.CategoryIcons.forName(catName));
        h.icon.setImageTintList(android.content.res.ColorStateList.valueOf(color));

        h.itemView.setOnClickListener(v -> onClick.onClick(e));
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView merchant, categoryDate, amount;
        final View badgeBg;
        final android.widget.ImageView icon;
        VH(@NonNull View v) {
            super(v);
            merchant = v.findViewById(R.id.text_merchant);
            categoryDate = v.findViewById(R.id.text_category_date);
            amount = v.findViewById(R.id.text_amount);
            badgeBg = v.findViewById(R.id.icon_badge_bg);
            icon = v.findViewById(R.id.icon_category);
        }
    }
}
