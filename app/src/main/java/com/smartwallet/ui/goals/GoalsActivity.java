package com.smartwallet.ui.goals;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.smartwallet.R;
import com.smartwallet.util.MoneyUtil;

import java.math.BigDecimal;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class GoalsActivity extends AppCompatActivity {

    private static final String CURRENCY = "INR";

    private GoalsViewModel vm;
    private GoalAdapter adapter;
    private RecyclerView recycler;
    private View emptyView;
    private TextView headerSummary;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_goals);
        vm = new ViewModelProvider(this).get(GoalsViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recycler = findViewById(R.id.recycler);
        emptyView = findViewById(R.id.empty_view);
        headerSummary = findViewById(R.id.header_summary);

        adapter = new GoalAdapter(this::showContributeDialog);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> showAddGoalDialog());

        vm.getGoals().observe(this, goals -> {
            adapter.submit(goals);
            boolean empty = goals == null || goals.isEmpty();
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
            recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        });

        vm.getSuggestion().observe(this, minor -> {
            if (minor != null && minor > 0) {
                headerSummary.setVisibility(View.VISIBLE);
                headerSummary.setText(getString(R.string.suggested_contribution,
                        MoneyUtil.format(minor, CURRENCY)));
            } else {
                headerSummary.setVisibility(View.GONE);
            }
        });
    }

    private void showAddGoalDialog() {
        LinearLayout layout = dialogColumn();
        EditText name = addField(layout, getString(R.string.goal_name_hint), false);
        EditText target = addField(layout, getString(R.string.goal_target_hint), true);

        new AlertDialog.Builder(this)
                .setTitle(R.string.new_goal)
                .setView(layout)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String n = name.getText().toString().trim();
                    String t = target.getText().toString().trim();
                    if (n.isEmpty() || t.isEmpty()) return;
                    long minor = MoneyUtil.toMinor(new BigDecimal(t), CURRENCY);
                    vm.createGoal(n, minor, CURRENCY);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showContributeDialog(com.smartwallet.data.model.SavingsGoalWithProgress goal) {
        LinearLayout layout = dialogColumn();
        EditText amount = addField(layout, getString(R.string.field_amount), true);

        new AlertDialog.Builder(this)
                .setTitle(R.string.add_contribution)
                .setView(layout)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String a = amount.getText().toString().trim();
                    if (a.isEmpty()) return;
                    long minor = MoneyUtil.toMinor(new BigDecimal(a), goal.currency);
                    vm.addContribution(goal.goalId, minor, goal.currency);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ----- tiny dialog builders (avoids one-off layout files) -----

    private LinearLayout dialogColumn() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        l.setPadding(pad, pad / 2, pad, 0);
        return l;
    }

    private EditText addField(LinearLayout parent, String hint, boolean numeric) {
        EditText e = new EditText(this);
        e.setHint(hint);
        if (numeric) e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        parent.addView(e);
        return e;
    }
}
