package com.smartwallet.ui.groups;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.smartwallet.R;
import com.smartwallet.ml.SettleUpCalculator;
import com.smartwallet.util.MoneyUtil;

import java.util.List;
import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class GroupDetailActivity extends AppCompatActivity {

    public static final String EXTRA_GROUP_ID = "extra_group_id";

    private GroupDetailViewModel vm;
    private String groupId;
    private TextView settlementText;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_group_detail);
        vm = new ViewModelProvider(this).get(GroupDetailViewModel.class);

        groupId = getIntent().getStringExtra(EXTRA_GROUP_ID);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        settlementText = findViewById(R.id.text_settlement);

        MaterialButton shareButton = findViewById(R.id.button_share);
        shareButton.setOnClickListener(v -> vm.prepareShare(groupId));

        vm.getGroupName().observe(this, name -> {
            if (name != null) toolbar.setTitle(name);
        });

        vm.getTransfers().observe(this, this::renderSettlement);

        vm.getShareText().observe(this, text -> {
            if (text == null) return;
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(send, getString(R.string.share_summary)));
        });

        if (groupId != null) vm.load(groupId);
    }

    private void renderSettlement(List<SettleUpCalculator.Transfer> transfers) {
        if (transfers == null || transfers.isEmpty()) {
            settlementText.setText(R.string.all_settled);
            return;
        }
        String symbol = MoneyUtil.symbol(vm.getCurrency());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < transfers.size(); i++) {
            SettleUpCalculator.Transfer t = transfers.get(i);
            if (i > 0) sb.append("\n");
            sb.append(t.from).append("  →  ").append(t.to).append("   ")
              .append(symbol)
              .append(String.format(Locale.US, "%.2f", t.amountMinor / 100.0));
        }
        settlementText.setText(sb.toString());
    }
}
