package com.smartwallet.ui.drafts;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.smartwallet.R;
import com.smartwallet.data.local.entity.ExpenseEntity;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class DraftsActivity extends AppCompatActivity implements DraftAdapter.Actions {

    private DraftsViewModel vm;
    private DraftAdapter adapter;
    private RecyclerView recycler;
    private View emptyView;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_drafts);
        vm = new ViewModelProvider(this).get(DraftsViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recycler = findViewById(R.id.recycler);
        emptyView = findViewById(R.id.empty_view);

        adapter = new DraftAdapter(this);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        vm.getDrafts().observe(this, drafts -> {
            adapter.submit(drafts);
            boolean empty = drafts == null || drafts.isEmpty();
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
            recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        });
    }

    @Override
    public void onConfirm(ExpenseEntity e) { vm.confirm(e.id); }

    @Override
    public void onDiscard(ExpenseEntity e) { vm.discard(e.id); }
}
