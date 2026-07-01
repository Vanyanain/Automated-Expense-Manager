package com.smartwallet.ui.groups;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.smartwallet.R;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class GroupsActivity extends AppCompatActivity {

    private static final String CURRENCY = "INR";

    private GroupsViewModel vm;
    private GroupAdapter adapter;
    private RecyclerView recycler;
    private View emptyView;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_groups);
        vm = new ViewModelProvider(this).get(GroupsViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recycler = findViewById(R.id.recycler);
        emptyView = findViewById(R.id.empty_view);

        adapter = new GroupAdapter(this::openGroup);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> showCreateDialog());

        vm.getGroups().observe(this, groups -> {
            adapter.submit(groups);
            boolean empty = groups == null || groups.isEmpty();
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
            recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        });
    }

    private void openGroup(com.smartwallet.data.local.entity.SplitGroupEntity g) {
        Intent i = new Intent(this, GroupDetailActivity.class);
        i.putExtra(GroupDetailActivity.EXTRA_GROUP_ID, g.id);
        startActivity(i);
    }

    private void showCreateDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        EditText name = new EditText(this);
        name.setHint(R.string.group_name_hint);
        layout.addView(name);

        EditText members = new EditText(this);
        members.setHint(R.string.group_members_hint);
        layout.addView(members);

        new AlertDialog.Builder(this)
                .setTitle(R.string.new_group)
                .setView(layout)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String n = name.getText().toString().trim();
                    String m = members.getText().toString().trim();
                    if (n.isEmpty()) return;
                    vm.createGroup(n, m, CURRENCY);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
