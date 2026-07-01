package com.smartwallet.ui.shopping;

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
import com.smartwallet.data.model.ShoppingListSummary;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ShoppingListsActivity extends AppCompatActivity {

    private ShoppingListsViewModel vm;
    private ShoppingListAdapter adapter;
    private RecyclerView recycler;
    private View emptyView;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopping_lists);
        vm = new ViewModelProvider(this).get(ShoppingListsViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recycler = findViewById(R.id.recycler);
        emptyView = findViewById(R.id.empty_view);

        adapter = new ShoppingListAdapter(this::openList);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> showCreateDialog());

        vm.getLists().observe(this, lists -> {
            adapter.submit(lists);
            boolean empty = lists == null || lists.isEmpty();
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
            recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        });
    }

    private void openList(ShoppingListSummary s) {
        Intent i = new Intent(this, ShoppingListDetailActivity.class);
        i.putExtra(ShoppingListDetailActivity.EXTRA_LIST_ID, s.listId);
        i.putExtra(ShoppingListDetailActivity.EXTRA_LIST_NAME, s.name);
        startActivity(i);
    }

    private void showCreateDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);
        EditText name = new EditText(this);
        name.setHint(R.string.list_name_hint);
        layout.addView(name);

        new AlertDialog.Builder(this)
                .setTitle(R.string.new_list)
                .setView(layout)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String n = name.getText().toString().trim();
                    if (!n.isEmpty()) vm.createList(n);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
