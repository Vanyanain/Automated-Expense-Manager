package com.smartwallet.ui.expenses;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.smartwallet.R;
import com.smartwallet.data.local.entity.CategoryEntity;
import com.smartwallet.data.local.entity.ExpenseEntity;

import java.util.HashMap;
import java.util.Map;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ExpensesFragment extends Fragment {

    private ExpensesViewModel vm;
    private ExpensesAdapter adapter;
    private RecyclerView recycler;
    private View emptyView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_expenses, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(this).get(ExpensesViewModel.class);

        recycler = view.findViewById(R.id.recycler_expenses);
        emptyView = view.findViewById(R.id.empty_view);

        adapter = new ExpensesAdapter(this::openDetail);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        setupSwipeToDelete();
        setupSearch(view);
        setupFilters(view);
        observe();
    }

    private void observe() {
        vm.getCategories().observe(getViewLifecycleOwner(), cats -> {
            Map<Long, String> names = new HashMap<>();
            if (cats != null) for (CategoryEntity c : cats) names.put(c.id, c.name);
            adapter.setCategoryNames(names);
        });

        vm.getExpenses().observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            boolean empty = list == null || list.isEmpty();
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
            recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        });
    }

    private void setupSearch(View view) {
        TextInputEditText search = view.findViewById(R.id.search_input);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                vm.setQuery(s.toString());
            }
        });
    }

    private void setupFilters(View view) {
        ChipGroup chips = view.findViewById(R.id.filter_chips);
        chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_week) vm.setFilter(ExpensesViewModel.Filter.WEEK);
            else if (id == R.id.chip_month) vm.setFilter(ExpensesViewModel.Filter.MONTH);
            else vm.setFilter(ExpensesViewModel.Filter.ALL);
        });
    }

    private void setupSwipeToDelete() {
        ItemTouchHelper helper = new ItemTouchHelper(
            new ItemTouchHelper.SimpleCallback(0,
                    ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
                @Override
                public boolean onMove(@NonNull RecyclerView rv,
                                      @NonNull RecyclerView.ViewHolder vh,
                                      @NonNull RecyclerView.ViewHolder t) { return false; }

                @Override
                public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                    int pos = vh.getBindingAdapterPosition();
                    ExpenseEntity e = adapter.getCurrentList().get(pos);
                    vm.softDelete(e.id);
                    Snackbar.make(recycler, R.string.expense_deleted, Snackbar.LENGTH_LONG)
                            .setAction(R.string.undo, v -> vm.restore(e.id))
                            .show();
                }
            });
        helper.attachToRecyclerView(recycler);
    }

    private void openDetail(ExpenseEntity e) {
        Intent i = new Intent(requireContext(), ExpenseDetailActivity.class);
        i.putExtra(ExpenseDetailActivity.EXTRA_EXPENSE_ID, e.id);
        startActivity(i);
    }
}
