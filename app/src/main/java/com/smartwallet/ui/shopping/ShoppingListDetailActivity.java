package com.smartwallet.ui.shopping;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.smartwallet.R;
import com.smartwallet.util.MoneyUtil;

import java.math.BigDecimal;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ShoppingListDetailActivity extends AppCompatActivity {

    public static final String EXTRA_LIST_ID = "extra_list_id";
    public static final String EXTRA_LIST_NAME = "extra_list_name";

    private ShoppingListDetailViewModel vm;
    private ShoppingItemAdapter adapter;
    private long listId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopping_list_detail);
        vm = new ViewModelProvider(this).get(ShoppingListDetailViewModel.class);

        listId = getIntent().getLongExtra(EXTRA_LIST_ID, -1);
        String name = getIntent().getStringExtra(EXTRA_LIST_NAME);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (name != null) toolbar.setTitle(name);
        toolbar.setNavigationOnClickListener(v -> finish());

        RecyclerView recycler = findViewById(R.id.recycler);
        adapter = new ShoppingItemAdapter((item, purchased) -> vm.setPurchased(item.id, purchased));
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> showAddItemDialog());

        MaterialButton convert = findViewById(R.id.button_convert);
        convert.setOnClickListener(v -> vm.convert(listId));

        vm.getItems(listId).observe(this, adapter::submit);
        vm.getConverted().observe(this, expenseId -> {
            if (expenseId != null) {
                Toast.makeText(this, R.string.convert_to_expense, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Mark items purchased with a price first",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showAddItemDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        EditText name = new EditText(this);
        name.setHint(R.string.add_item_hint);
        layout.addView(name);

        EditText price = new EditText(this);
        price.setHint(R.string.field_amount);
        price.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(price);

        new AlertDialog.Builder(this)
                .setTitle(R.string.add_item_hint)
                .setView(layout)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) return;
                    String p = price.getText().toString().trim();
                    Long unit = p.isEmpty() ? null : MoneyUtil.toMinor(new BigDecimal(p), "INR");
                    vm.addItem(listId, n, unit, 1);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
