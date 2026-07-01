package com.smartwallet.ui.reports;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.smartwallet.data.local.dao.CategoryDao;
import com.smartwallet.data.local.dao.ExpenseDao;
import com.smartwallet.data.local.entity.CategoryEntity;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.util.AppExecutors;
import com.smartwallet.util.CsvExporter;
import com.smartwallet.util.DateUtil;
import com.smartwallet.util.ExcelExporter;
import com.smartwallet.util.PdfExporter;

import java.io.File;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

/**
 * Generates report exports (CSV / Excel / PDF) for a date range, optionally
 * limited to tax-deductible expenses. File IO runs off the main thread; the
 * resulting file is posted back for the Activity to share.
 */
@HiltViewModel
public class ReportsViewModel extends AndroidViewModel {

    public enum Format { CSV, EXCEL, PDF }

    private final ExpenseDao expenseDao;
    private final CategoryDao categoryDao;
    private final AppExecutors executors;

    private final MutableLiveData<File> exportedFile = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    @Inject
    public ReportsViewModel(@NonNull Application app, ExpenseDao expenseDao,
                            CategoryDao categoryDao, AppExecutors executors) {
        super(app);
        this.expenseDao = expenseDao;
        this.categoryDao = categoryDao;
        this.executors = executors;
    }

    public LiveData<File> getExportedFile() { return exportedFile; }
    public LiveData<String> getError() { return error; }

    public void export(Format format, boolean taxOnly) {
        executors.disk().execute(() -> {
            try {
                long now = System.currentTimeMillis();
                long from = DateUtil.startOfMonthUtc(now);
                long to = DateUtil.endOfMonthUtc(now);

                List<ExpenseEntity> expenses = taxOnly
                        ? expenseDao.getTaxDeductibleInRangeSync(from, to)
                        : expenseDao.getInRangeSync(from, to);

                Map<Long, String> categoryNames = new HashMap<>();
                for (CategoryEntity c : categoryDao.getAllSync()) categoryNames.put(c.id, c.name);

                File dir = new File(getApplication().getCacheDir(), "exports");
                if (!dir.exists()) dir.mkdirs();

                File out;
                switch (format) {
                    case CSV: {
                        out = new File(dir, "report.csv");
                        String csv = CsvExporter.toCsv(expenses, categoryNames, null);
                        try (FileOutputStream fos = new FileOutputStream(out)) {
                            fos.write(csv.getBytes("UTF-8"));
                        }
                        break;
                    }
                    case EXCEL: {
                        out = new File(dir, "report.xlsx");
                        try (FileOutputStream fos = new FileOutputStream(out)) {
                            ExcelExporter.write(fos, expenses, categoryNames, null);
                        }
                        break;
                    }
                    case PDF:
                    default: {
                        out = new File(dir, "report.pdf");
                        String title = taxOnly ? "Tax-deductible report" : "Expense report";
                        try (FileOutputStream fos = new FileOutputStream(out)) {
                            PdfExporter.write(fos, title, from, to, expenses, categoryNames);
                        }
                        break;
                    }
                }
                exportedFile.postValue(out);
            } catch (Exception e) {
                error.postValue(e.getMessage() != null ? e.getMessage() : "Export failed");
            }
        });
    }
}
