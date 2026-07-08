package com.smartwallet.ui.analytics;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.smartwallet.R;
import com.smartwallet.data.local.entity.CategoryEntity;
import com.smartwallet.data.model.CategoryTotal;
import com.smartwallet.ui.common.CategoryColors;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AnalyticsFragment extends Fragment {

    private AnalyticsViewModel vm;
    private BarChart barChart;
    private BarChart categoryChart;
    private final Map<Long, String> categoryNames = new HashMap<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_analytics, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(this).get(AnalyticsViewModel.class);
        barChart = view.findViewById(R.id.bar_chart);
        categoryChart = view.findViewById(R.id.category_bar_chart);

        styleBar(barChart);
        styleBar(categoryChart);

        observe();
    }

    private void observe() {
        vm.getMonthTotals().observe(getViewLifecycleOwner(), months -> {
            if (months == null || months.isEmpty()) { barChart.clear(); barChart.invalidate(); return; }
            List<BarEntry> entries = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            for (int i = 0; i < months.size(); i++) {
                entries.add(new BarEntry(i, months.get(i).totalMinor / 100f));
                labels.add(months.get(i).label);
            }
            BarDataSet set = new BarDataSet(entries, "Monthly spend");
            set.setColor(requireContext().getColor(R.color.primary));
            set.setDrawValues(true);
            set.setValueTextSize(11f);
            set.setValueTextColor(themeOnSurfaceVariant());
            set.setValueFormatter(rupeeFormatter());
            BarData data = new BarData(set);
            data.setBarWidth(0.5f);
            barChart.setData(data);
            barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
            barChart.getXAxis().setLabelCount(labels.size());
            barChart.invalidate();
            barChart.animateY(600);
        });

        vm.getCategories().observe(getViewLifecycleOwner(), cats -> {
            categoryNames.clear();
            if (cats != null) for (CategoryEntity c : cats) categoryNames.put(c.id, c.name);
            renderCategory(vm.getCurrentCategoryBreakdown().getValue());
        });

        vm.getCurrentCategoryBreakdown().observe(getViewLifecycleOwner(), this::renderCategory);
    }

    private void renderCategory(List<CategoryTotal> breakdown) {
        if (breakdown == null || breakdown.isEmpty()) {
            categoryChart.clear(); categoryChart.invalidate(); return;
        }
        List<BarEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < breakdown.size(); i++) {
            CategoryTotal ct = breakdown.get(i);
            String name = ct.categoryId == null ? "Other"
                    : categoryNames.getOrDefault(ct.categoryId, "Other");
            entries.add(new BarEntry(i, ct.totalMinor / 100f));
            colors.add(CategoryColors.forName(name));
            labels.add(name);
        }
        BarDataSet set = new BarDataSet(entries, "By category");
        set.setColors(colors);
        set.setDrawValues(true);
        set.setValueTextSize(11f);
        set.setValueTextColor(themeOnSurfaceVariant());
        set.setValueFormatter(rupeeFormatter());
        BarData data = new BarData(set);
        data.setBarWidth(0.6f);
        categoryChart.setData(data);
        categoryChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        categoryChart.getXAxis().setLabelCount(labels.size());
        // Long category names overlap when several bars share the axis.
        categoryChart.getXAxis().setLabelRotationAngle(labels.size() > 3 ? -30f : 0f);
        categoryChart.invalidate();
        categoryChart.animateY(600);
    }

    private void styleBar(BarChart chart) {
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.getAxisRight().setEnabled(false);
        chart.setFitBars(true);
        chart.setTouchEnabled(false);
        chart.setNoDataText(getString(R.string.no_data_yet));
        chart.setNoDataTextColor(themeOnSurfaceVariant());
        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawGridLines(false);
        x.setDrawAxisLine(false);
        x.setGranularity(1f);
        x.setTextSize(11f);
        x.setTextColor(themeOnSurfaceVariant());
        com.github.mikephil.charting.components.YAxis y = chart.getAxisLeft();
        y.setTextColor(themeOnSurfaceVariant());
        y.setDrawAxisLine(false);
        y.setAxisMinimum(0f);
        y.setGridColor(0x1F000000);
        y.enableGridDashedLine(8f, 8f, 0f);
        y.setValueFormatter(rupeeFormatter());
        y.setSpaceTop(24f);
    }

    private com.github.mikephil.charting.formatter.ValueFormatter rupeeFormatter() {
        return new com.github.mikephil.charting.formatter.ValueFormatter() {
            @Override public String getFormattedValue(float value) {
                return com.smartwallet.util.MoneyUtil.symbol("INR") + (int) value;
            }
        };
    }

    private int themeOnSurfaceVariant() {
        android.util.TypedValue tv = new android.util.TypedValue();
        requireContext().getTheme().resolveAttribute(
                com.google.android.material.R.attr.colorOnSurfaceVariant, tv, true);
        return tv.data;
    }
}
