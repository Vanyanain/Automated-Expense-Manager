package com.smartwallet.ui.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.smartwallet.R;
import com.smartwallet.data.local.entity.CategoryEntity;
import com.smartwallet.ui.common.CategoryColors;
import com.smartwallet.util.MoneyUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import android.widget.TextView;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Dashboard: monthly summary, category pie chart, daily-spend line chart,
 * top merchants. Reads everything reactively from {@link DashboardViewModel}.
 */
@AndroidEntryPoint
public class DashboardFragment extends Fragment {

    private DashboardViewModel vm;

    private TextView textTotalSpent, textIncome, textNet, pieEmpty, emptyHint;
    private PieChart pieChart;
    private LineChart lineChart;
    private RecyclerView recyclerMerchants;
    private final MerchantAdapter merchantAdapter = new MerchantAdapter();

    /** Resolved category id → name, kept current from the categories LiveData. */
    private final Map<Long, String> categoryNames = new HashMap<>();

    private static final String CURRENCY = "INR";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(this).get(DashboardViewModel.class);

        textTotalSpent = view.findViewById(R.id.text_total_spent);
        textIncome = view.findViewById(R.id.text_income);
        textNet = view.findViewById(R.id.text_net);
        pieChart = view.findViewById(R.id.pie_chart);
        pieEmpty = view.findViewById(R.id.pie_empty);
        lineChart = view.findViewById(R.id.line_chart);
        emptyHint = view.findViewById(R.id.empty_hint);
        recyclerMerchants = view.findViewById(R.id.recycler_merchants);

        recyclerMerchants.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerMerchants.setAdapter(merchantAdapter);

        view.findViewById(R.id.button_settings).setOnClickListener(v ->
                startActivity(new android.content.Intent(requireContext(),
                        com.smartwallet.ui.settings.SettingsActivity.class)));

        view.findViewById(R.id.button_more).setOnClickListener(v ->
                startActivity(new android.content.Intent(requireContext(),
                        com.smartwallet.ui.more.MoreActivity.class)));

        view.findViewById(R.id.button_voice_add).setOnClickListener(v ->
                startActivity(new android.content.Intent(requireContext(),
                        com.smartwallet.ui.dashboard.VoiceAddActivity.class)));

        view.findViewById(R.id.card_drafts).setOnClickListener(v ->
                startActivity(new android.content.Intent(requireContext(),
                        com.smartwallet.ui.drafts.DraftsActivity.class)));

        stylePie();
        styleLine();

        observe();
    }

    private void observe() {
        vm.getCategories().observe(getViewLifecycleOwner(), cats -> {
            categoryNames.clear();
            if (cats != null) {
                for (CategoryEntity c : cats) categoryNames.put(c.id, c.name);
            }
            // Re-render pie if breakdown already arrived.
            if (vm.getCategoryBreakdown().getValue() != null) {
                renderPie(vm.getCategoryBreakdown().getValue());
            }
        });

        vm.getHealthScore().observe(getViewLifecycleOwner(), score -> {
            android.widget.TextView t = requireView().findViewById(R.id.text_health_score);
            if (score != null) t.setText(String.valueOf(score.total));
        });

        vm.getStreak().observe(getViewLifecycleOwner(), streak -> {
            android.widget.TextView t = requireView().findViewById(R.id.text_streak);
            if (streak != null && streak > 0) {
                t.setText(getString(R.string.streak_days, streak));
                t.setVisibility(View.VISIBLE);
            } else {
                t.setVisibility(View.GONE);
            }
        });

        vm.getAnomalies().observe(getViewLifecycleOwner(), anomalies -> {
            android.widget.TextView t = requireView().findViewById(R.id.text_anomaly);
            if (anomalies != null && !anomalies.isEmpty()) {
                com.smartwallet.ml.AnomalyDetector.Anomaly a = anomalies.get(0);
                String cat = categoryNames.containsKey(a.categoryId)
                        ? categoryNames.get(a.categoryId) : "a category";
                t.setText(getString(R.string.insight_anomaly,
                        MoneyUtil.format(a.amountMinor, CURRENCY), cat));
                t.setVisibility(View.VISIBLE);
            } else {
                t.setVisibility(View.GONE);
            }
        });

        vm.getPendingDraftCount().observe(getViewLifecycleOwner(), count -> {
            View card = requireView().findViewById(R.id.card_drafts);
            android.widget.TextView t = requireView().findViewById(R.id.text_drafts);
            if (count != null && count > 0) {
                t.setText(getString(R.string.drafts_title) + " (" + count + ")");
                card.setVisibility(View.VISIBLE);
            } else {
                card.setVisibility(View.GONE);
            }
        });

        vm.getTotalSpent().observe(getViewLifecycleOwner(), spent -> {
            long s = spent == null ? 0 : spent;
            textTotalSpent.setText(MoneyUtil.format(s, CURRENCY));
            updateNet();
            emptyHint.setVisibility(s == 0 ? View.VISIBLE : View.GONE);
        });

        vm.getTotalIncome().observe(getViewLifecycleOwner(), income -> {
            long i = income == null ? 0 : income;
            textIncome.setText(MoneyUtil.format(i, CURRENCY));
            updateNet();
        });

        vm.getCategoryBreakdown().observe(getViewLifecycleOwner(), this::renderPie);

        vm.getDailyTotals().observe(getViewLifecycleOwner(), daily -> {
            List<Entry> entries = new ArrayList<>();
            if (daily != null) {
                for (int i = 0; i < daily.size(); i++) {
                    entries.add(new Entry(i, daily.get(i).totalMinor / 100f));
                }
            }
            if (entries.isEmpty()) {
                lineChart.clear();
                lineChart.invalidate();
                return;
            }
            int brand = requireContext().getColor(R.color.primary);
            LineDataSet set = new LineDataSet(entries, "Daily");
            set.setColor(brand);
            set.setLineWidth(2.5f);
            set.setDrawCircles(false);
            set.setMode(LineDataSet.Mode.CUBIC_BEZIER);
            set.setDrawFilled(true);
            set.setFillColor(brand);
            set.setFillAlpha(40);
            set.setDrawValues(false);
            lineChart.setData(new LineData(set));
            lineChart.invalidate();
            lineChart.animateX(600);
        });

        vm.getTopMerchants().observe(getViewLifecycleOwner(),
                merchants -> merchantAdapter.submit(merchants, CURRENCY));
    }

    private void updateNet() {
        Long income = vm.getTotalIncome().getValue();
        Long spent = vm.getTotalSpent().getValue();
        long net = (income == null ? 0 : income) - (spent == null ? 0 : spent);
        textNet.setText(MoneyUtil.format(net, CURRENCY));
    }

    private void renderPie(List<com.smartwallet.data.model.CategoryTotal> breakdown) {
        if (breakdown == null || breakdown.isEmpty()) {
            pieChart.setVisibility(View.GONE);
            pieEmpty.setVisibility(View.VISIBLE);
            return;
        }
        pieChart.setVisibility(View.VISIBLE);
        pieEmpty.setVisibility(View.GONE);

        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        long totalMinor = 0;
        for (com.smartwallet.data.model.CategoryTotal ct : breakdown) {
            String name = ct.categoryId == null ? "Other"
                    : categoryNames.getOrDefault(ct.categoryId, "Other");
            entries.add(new PieEntry(ct.totalMinor / 100f, name));
            colors.add(CategoryColors.forName(name));
            totalMinor += ct.totalMinor;
        }
        PieDataSet set = new PieDataSet(entries, "");
        set.setColors(colors);
        set.setSliceSpace(3f);
        set.setSelectionShift(4f);
        set.setValueTextColor(0xFFFFFFFF);
        set.setValueTextSize(11f);
        set.setValueFormatter(new ValueFormatter() {
            @Override public String getFormattedValue(float value) {
                return MoneyUtil.symbol(CURRENCY) + (int) value;
            }
        });
        // Center label: total spend inside the donut hole.
        android.text.SpannableString center = new android.text.SpannableString(
                MoneyUtil.format(totalMinor, CURRENCY) + "\ntotal");
        int split = center.length() - "total".length();
        center.setSpan(new android.text.style.RelativeSizeSpan(1.5f), 0, split - 1, 0);
        center.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, split - 1, 0);
        center.setSpan(new android.text.style.ForegroundColorSpan(
                requireContext().getColor(R.color.on_surface)), 0, split - 1, 0);
        center.setSpan(new android.text.style.ForegroundColorSpan(
                requireContext().getColor(R.color.on_surface_variant)), split, center.length(), 0);
        pieChart.setCenterText(center);
        pieChart.setData(new PieData(set));
        pieChart.invalidate();
        pieChart.animateY(600);
    }

    private void stylePie() {
        pieChart.setUsePercentValues(false);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(0x00000000);
        pieChart.setHoleRadius(62f);
        pieChart.setTransparentCircleRadius(66f);
        pieChart.setDrawEntryLabels(false);
        pieChart.setCenterTextSize(14f);
        pieChart.setExtraOffsets(0f, 4f, 0f, 4f);
        Description d = new Description(); d.setText("");
        pieChart.setDescription(d);
        Legend l = pieChart.getLegend();
        l.setEnabled(true);
        l.setWordWrapEnabled(true);
        l.setForm(Legend.LegendForm.CIRCLE);
        l.setFormSize(9f);
        l.setTextSize(12f);
        l.setXEntrySpace(14f);
        l.setYEntrySpace(4f);
        l.setTextColor(themeOnSurfaceVariant());
    }

    private void styleLine() {
        lineChart.getAxisRight().setEnabled(false);
        lineChart.getDescription().setEnabled(false);
        lineChart.getLegend().setEnabled(false);
        lineChart.setDrawGridBackground(false);
        lineChart.setTouchEnabled(false);
        XAxis x = lineChart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawGridLines(false);
        x.setDrawAxisLine(false);
        x.setTextColor(themeOnSurfaceVariant());
        x.setGranularity(1f);
        com.github.mikephil.charting.components.YAxis y = lineChart.getAxisLeft();
        y.setTextColor(themeOnSurfaceVariant());
        y.setDrawAxisLine(false);
        y.setGridColor(0x1F000000);
        y.enableGridDashedLine(8f, 8f, 0f);
        y.setAxisMinimum(0f);
        y.setValueFormatter(new ValueFormatter() {
            @Override public String getFormattedValue(float value) {
                return MoneyUtil.symbol(CURRENCY) + (int) value;
            }
        });
        lineChart.setExtraBottomOffset(8f);
    }

    private int themeOnSurfaceVariant() {
        android.util.TypedValue tv = new android.util.TypedValue();
        requireContext().getTheme().resolveAttribute(
                com.google.android.material.R.attr.colorOnSurfaceVariant, tv, true);
        return tv.data;
    }
}
