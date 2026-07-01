package com.smartwallet.ui.subscriptions;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.smartwallet.R;
import com.smartwallet.ml.SubscriptionDetector;
import com.smartwallet.util.MoneyUtil;

import java.math.BigDecimal;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SubscriptionsActivity extends AppCompatActivity {

    private static final String CURRENCY = "INR";
    private static final String[] FREQS = {"MONTHLY", "WEEKLY", "YEARLY", "DAILY"};

    private SubscriptionsViewModel vm;
    private SubscriptionAdapter adapter;
    private RecyclerView recycler;
    private View emptyView;
    private TextView headerSummary;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subscriptions);
        vm = new ViewModelProvider(this).get(SubscriptionsViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.subscriptions_menu);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_detect) {
                Toast.makeText(this, R.string.detect_subs, Toast.LENGTH_SHORT).show();
                vm.detectFromHistory();
                return true;
            }
            return false;
        });

        recycler = findViewById(R.id.recycler);
        emptyView = findViewById(R.id.empty_view);
        headerSummary = findViewById(R.id.header_summary);

        adapter = new SubscriptionAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> showAddDialog());

        vm.getSubscriptions().observe(this, subs -> {
            adapter.submit(subs);
            boolean empty = subs == null || subs.isEmpty();
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
            recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
            long monthly = vm.monthlyTotal(subs);
            headerSummary.setVisibility(empty ? View.GONE : View.VISIBLE);
            headerSummary.setText(getString(R.string.monthly_total,
                    MoneyUtil.format(monthly, CURRENCY)));
        });

        vm.getDetected().observe(this, this::showDetected);
    }

    private void showAddDialog() {
        LinearLayout layout = dialogColumn();
        EditText name = new EditText(this);
        name.setHint(R.string.field_merchant);
        layout.addView(name);

        EditText amount = new EditText(this);
        amount.setHint(R.string.field_amount);
        amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(amount);

        AutoCompleteTextView freq = new AutoCompleteTextView(this);
        freq.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, FREQS));
        freq.setText(FREQS[0], false);
        freq.setInputType(0);
        layout.addView(freq);

        new AlertDialog.Builder(this)
                .setTitle(R.string.new_subscription)
                .setView(layout)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String n = name.getText().toString().trim();
                    String a = amount.getText().toString().trim();
                    String f = freq.getText().toString().trim();
                    if (n.isEmpty() || a.isEmpty()) return;
                    vm.create(n, MoneyUtil.toMinor(new BigDecimal(a), CURRENCY),
                            f.isEmpty() ? "MONTHLY" : f, CURRENCY);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showDetected(List<SubscriptionDetector.Candidate> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            Toast.makeText(this, getString(R.string.detected_count, 0), Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            SubscriptionDetector.Candidate c = candidates.get(i);
            labels[i] = c.merchant + " — " + MoneyUtil.format(c.typicalAmountMinor, CURRENCY)
                    + " (" + c.cadence.name().toLowerCase() + ")";
        }
        boolean[] checked = new boolean[candidates.size()];
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.detected_count, candidates.size()))
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton(R.string.save, (d, w) -> {
                    for (int i = 0; i < candidates.size(); i++) {
                        if (checked[i]) vm.acceptCandidate(candidates.get(i), CURRENCY);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private LinearLayout dialogColumn() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        l.setPadding(pad, pad / 2, pad, 0);
        return l;
    }
}
