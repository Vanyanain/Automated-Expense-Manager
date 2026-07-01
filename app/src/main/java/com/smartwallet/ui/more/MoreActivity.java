package com.smartwallet.ui.more;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.smartwallet.R;
import com.smartwallet.ui.goals.GoalsActivity;
import com.smartwallet.ui.groups.GroupsActivity;
import com.smartwallet.ui.reports.ReportsActivity;
import com.smartwallet.ui.shopping.ShoppingListsActivity;
import com.smartwallet.ui.subscriptions.SubscriptionsActivity;

import dagger.hilt.android.AndroidEntryPoint;

/** Hub for the advanced features added in Phase 4. */
@AndroidEntryPoint
public class MoreActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_more);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        bindRow(R.id.row_groups, R.drawable.ic_group, R.string.more_groups, GroupsActivity.class);
        bindRow(R.id.row_goals, R.drawable.ic_goal_target, R.string.more_goals, GoalsActivity.class);
        bindRow(R.id.row_subscriptions, R.drawable.ic_subscription, R.string.more_subscriptions, SubscriptionsActivity.class);
        bindRow(R.id.row_shopping, R.drawable.ic_cart, R.string.more_shopping, ShoppingListsActivity.class);
        bindRow(R.id.row_reports, R.drawable.ic_report, R.string.more_reports, ReportsActivity.class);
    }

    private void bindRow(int rowId, int iconRes, int labelRes, Class<?> target) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.row_icon)).setImageResource(iconRes);
        ((TextView) row.findViewById(R.id.row_label)).setText(labelRes);
        row.setOnClickListener(v -> startActivity(new Intent(this, target)));
    }
}
