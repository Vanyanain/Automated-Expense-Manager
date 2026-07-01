package com.smartwallet.util;

import androidx.annotation.NonNull;

import com.smartwallet.data.local.entity.ExpenseEntity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Builds a CSV document from expenses. Pure string work (no Android/IO), so the
 * escaping logic is unit-testable; the caller writes the returned string to a
 * file/stream.
 */
public final class CsvExporter {

    private CsvExporter() {}

    private static final String[] HEADERS =
            {"Date", "Merchant", "Category", "Account", "Amount", "Currency", "Type", "Notes"};

    /**
     * @param expenses     rows to export
     * @param categoryNames id -> name lookup (may be null)
     * @param accountNames  id -> name lookup (may be null)
     */
    @NonNull
    public static String toCsv(@NonNull List<ExpenseEntity> expenses,
                               Map<Long, String> categoryNames,
                               Map<Long, String> accountNames) {
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        StringBuilder sb = new StringBuilder();

        sb.append(String.join(",", HEADERS)).append("\r\n");

        for (ExpenseEntity e : expenses) {
            String category = e.categoryId != null && categoryNames != null
                    ? categoryNames.getOrDefault(e.categoryId, "") : "";
            String account = e.accountId != null && accountNames != null
                    ? accountNames.getOrDefault(e.accountId, "") : "";
            String amount = MoneyUtil.toMajor(e.amountMinor, e.currency).toPlainString();

            sb.append(escape(df.format(new Date(e.date)))).append(',');
            sb.append(escape(e.merchantName)).append(',');
            sb.append(escape(category)).append(',');
            sb.append(escape(account)).append(',');
            sb.append(escape(amount)).append(',');
            sb.append(escape(e.currency)).append(',');
            sb.append(escape(e.isIncome ? "Income" : "Expense")).append(',');
            sb.append(escape(e.notes != null ? e.notes : ""));
            sb.append("\r\n");
        }
        return sb.toString();
    }

    /**
     * RFC-4180 escaping: wrap in quotes if the field contains a comma, quote, or
     * newline, and double any embedded quotes.
     */
    static String escape(String field) {
        if (field == null) return "";
        boolean needsQuote = field.contains(",") || field.contains("\"")
                || field.contains("\n") || field.contains("\r");
        if (!needsQuote) return field;
        return "\"" + field.replace("\"", "\"\"") + "\"";
    }
}
