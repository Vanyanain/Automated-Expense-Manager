package com.smartwallet.ui.expenses;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.smartwallet.R;
import com.smartwallet.data.local.entity.AccountEntity;
import com.smartwallet.data.local.entity.CategoryEntity;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.ml.ParsedReceipt;
import com.smartwallet.util.MoneyUtil;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Add or edit an expense. Pre-fills from a ParsedReceipt (passed as extras from
 * the scan flow) and highlights low-confidence fields for review.
 */
@AndroidEntryPoint
public class ExpenseDetailActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE_ID = "expense_id";
    // Parsed-receipt extras (primitives, so we don't need JSON/Parcelable here)
    public static final String EXTRA_PARSED_MERCHANT = "p_merchant";
    public static final String EXTRA_PARSED_AMOUNT_MINOR = "p_amount_minor";
    public static final String EXTRA_PARSED_CURRENCY = "p_currency";
    public static final String EXTRA_PARSED_DATE = "p_date";
    public static final String EXTRA_PARSED_CONFIDENCE = "p_confidence";

    private ExpenseDetailViewModel vm;

    private TextInputEditText inputMerchant, inputAmount, inputDate, inputNotes;
    private MaterialAutoCompleteTextView inputCategory, inputAccount;
    private MaterialSwitch switchIncome;
    private View confidenceHint;
    private MaterialButton buttonSave, buttonDelete;

    private final SimpleDateFormat dateFmt = new SimpleDateFormat("d MMM yyyy", Locale.getDefault());

    private long selectedDate = System.currentTimeMillis();
    private String currency = "INR";

    private List<CategoryEntity> categories = new ArrayList<>();
    private List<AccountEntity> accounts = new ArrayList<>();
    private final Map<String, Long> categoryNameToId = new HashMap<>();
    private final Map<String, Long> accountNameToId = new HashMap<>();

    private String editingId;          // null = creating new
    private ExpenseEntity editingEntity;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_detail);
        vm = new ViewModelProvider(this).get(ExpenseDetailViewModel.class);

        bindViews();
        setupDatePicker();
        setupToolbar();
        observeDropdowns();

        editingId = getIntent().getStringExtra(EXTRA_EXPENSE_ID);
        if (editingId != null) {
            loadForEdit(editingId);
        } else {
            prefillFromParsedReceipt();
        }

        buttonSave.setOnClickListener(v -> onSave());
        buttonDelete.setOnClickListener(v -> onDelete());

        // Suggest a category as the user types the merchant (only when creating).
        if (editingId == null) {
            inputMerchant.addTextChangedListener(new SimpleWatcher(() -> {
                String m = text(inputMerchant);
                if (!m.isEmpty() && text(inputCategory).isEmpty()) {
                    inputCategory.setText(vm.suggestCategory(m), false);
                }
            }));
        }
    }

    private void bindViews() {
        inputMerchant = findViewById(R.id.input_merchant);
        inputAmount = findViewById(R.id.input_amount);
        inputDate = findViewById(R.id.input_date);
        inputNotes = findViewById(R.id.input_notes);
        inputCategory = findViewById(R.id.input_category);
        inputAccount = findViewById(R.id.input_account);
        switchIncome = findViewById(R.id.switch_income);
        confidenceHint = findViewById(R.id.confidence_hint);
        buttonSave = findViewById(R.id.button_save);
        buttonDelete = findViewById(R.id.button_delete);
        inputDate.setText(dateFmt.format(new Date(selectedDate)));
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupDatePicker() {
        inputDate.setOnClickListener(v -> {
            MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                    .setSelection(selectedDate)
                    .build();
            picker.addOnPositiveButtonClickListener(sel -> {
                selectedDate = sel;
                inputDate.setText(dateFmt.format(new Date(selectedDate)));
            });
            picker.show(getSupportFragmentManager(), "date");
        });
    }

    private void observeDropdowns() {
        vm.getCategories().observe(this, cats -> {
            categories = cats != null ? cats : new ArrayList<>();
            categoryNameToId.clear();
            List<String> names = new ArrayList<>();
            for (CategoryEntity c : categories) {
                names.add(c.name);
                categoryNameToId.put(c.name, c.id);
            }
            inputCategory.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_list_item_1, names));
        });

        vm.getAccounts().observe(this, accs -> {
            accounts = accs != null ? accs : new ArrayList<>();
            accountNameToId.clear();
            List<String> names = new ArrayList<>();
            for (AccountEntity a : accounts) {
                names.add(a.name);
                accountNameToId.put(a.name, a.id);
            }
            inputAccount.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_list_item_1, names));
            if (!names.isEmpty() && text(inputAccount).isEmpty()) {
                inputAccount.setText(names.get(0), false);
            }
        });
    }

    private void prefillFromParsedReceipt() {
        String merchant = getIntent().getStringExtra(EXTRA_PARSED_MERCHANT);
        if (merchant != null) inputMerchant.setText(merchant);

        if (getIntent().hasExtra(EXTRA_PARSED_AMOUNT_MINOR)) {
            long minor = getIntent().getLongExtra(EXTRA_PARSED_AMOUNT_MINOR, 0);
            currency = getIntent().getStringExtra(EXTRA_PARSED_CURRENCY);
            if (currency == null) currency = "INR";
            inputAmount.setText(MoneyUtil.toMajor(minor, currency).toPlainString());
        }
        if (getIntent().hasExtra(EXTRA_PARSED_DATE)) {
            long d = getIntent().getLongExtra(EXTRA_PARSED_DATE, selectedDate);
            selectedDate = d;
            inputDate.setText(dateFmt.format(new Date(selectedDate)));
        }
        float conf = getIntent().getFloatExtra(EXTRA_PARSED_CONFIDENCE, 1f);
        confidenceHint.setVisibility(conf < 0.6f ? View.VISIBLE : View.GONE);

        if (merchant != null) {
            inputCategory.setText(vm.suggestCategory(merchant), false);
        }
    }

    private void loadForEdit(String id) {
        buttonDelete.setVisibility(View.VISIBLE);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.edit_expense);

        vm.getExpense(id).observe(this, e -> {
            if (e == null) return;
            editingEntity = e;
            currency = e.currency;
            inputMerchant.setText(e.merchantName);
            inputAmount.setText(MoneyUtil.toMajor(e.amountMinor, e.currency).toPlainString());
            selectedDate = e.date;
            inputDate.setText(dateFmt.format(new Date(selectedDate)));
            if (e.notes != null) inputNotes.setText(e.notes);
            switchIncome.setChecked(e.isIncome);
            if (e.categoryId != null) {
                for (CategoryEntity c : categories) {
                    if (c.id == e.categoryId) { inputCategory.setText(c.name, false); break; }
                }
            }
            if (e.accountId != null) {
                for (AccountEntity a : accounts) {
                    if (a.id == e.accountId) { inputAccount.setText(a.name, false); break; }
                }
            }
        });
    }

    private void onSave() {
        String merchant = text(inputMerchant);
        String amountStr = text(inputAmount);
        if (amountStr.isEmpty()) {
            inputAmount.setError("Enter an amount");
            return;
        }
        long amountMinor;
        try {
            amountMinor = MoneyUtil.toMinor(new BigDecimal(amountStr), currency);
        } catch (NumberFormatException ex) {
            inputAmount.setError("Invalid amount");
            return;
        }

        String categoryName = text(inputCategory);
        Long categoryId = categoryNameToId.get(categoryName);
        String accountName = text(inputAccount);
        Long accountId = accountNameToId.get(accountName);

        ExpenseEntity e = editingEntity != null ? editingEntity : new ExpenseEntity();
        e.merchantName = merchant;
        e.amountMinor = amountMinor;
        e.currency = currency;
        e.date = selectedDate;
        e.categoryId = categoryId;
        e.accountId = accountId;
        e.notes = text(inputNotes).isEmpty() ? null : text(inputNotes);
        e.isIncome = switchIncome.isChecked();
        if (editingEntity == null) e.source = "MANUAL";

        long catIdForLearning = categoryId != null ? categoryId : -1L;
        vm.save(e, merchant, catIdForLearning, categoryName, this::finish);
    }

    private void onDelete() {
        if (editingId != null) vm.delete(editingId, this::finish);
    }

    private static String text(android.widget.EditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }

    /** Minimal TextWatcher that fires a runnable after text changes. */
    private static class SimpleWatcher implements TextWatcher {
        private final Runnable after;
        SimpleWatcher(Runnable after) { this.after = after; }
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void afterTextChanged(Editable s) { after.run(); }
    }
}
