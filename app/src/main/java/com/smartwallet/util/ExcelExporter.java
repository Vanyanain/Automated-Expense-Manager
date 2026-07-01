package com.smartwallet.util;

import androidx.annotation.NonNull;

import com.smartwallet.data.local.entity.ExpenseEntity;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Exports expenses to an XLSX workbook with a header row, one row per expense,
 * and a SUM formula totaling the amount column. The amount column holds numeric
 * (major-unit) values so Excel can sum them natively.
 */
public final class ExcelExporter {

    private ExcelExporter() {}

    public static void write(@NonNull OutputStream out,
                             @NonNull List<ExpenseEntity> expenses,
                             Map<Long, String> categoryNames,
                             Map<Long, String> accountNames) throws IOException {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Expenses");
            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

            // Header
            CellStyle headerStyle = wb.createCellStyle();
            Font bold = wb.createFont();
            bold.setBold(true);
            headerStyle.setFont(bold);

            String[] headers = {"Date", "Merchant", "Category", "Account",
                    "Amount", "Currency", "Type", "Notes"};
            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell c = header.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (ExpenseEntity e : expenses) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(df.format(new Date(e.date)));
                row.createCell(1).setCellValue(e.merchantName);
                row.createCell(2).setCellValue(e.categoryId != null && categoryNames != null
                        ? categoryNames.getOrDefault(e.categoryId, "") : "");
                row.createCell(3).setCellValue(e.accountId != null && accountNames != null
                        ? accountNames.getOrDefault(e.accountId, "") : "");
                row.createCell(4).setCellValue(
                        MoneyUtil.toMajor(e.amountMinor, e.currency).doubleValue());
                row.createCell(5).setCellValue(e.currency);
                row.createCell(6).setCellValue(e.isIncome ? "Income" : "Expense");
                row.createCell(7).setCellValue(e.notes != null ? e.notes : "");
            }

            // Total row with a SUM formula over the amount column (E).
            if (rowIdx > 1) {
                Row totalRow = sheet.createRow(rowIdx);
                Cell label = totalRow.createCell(3);
                label.setCellValue("Total");
                label.setCellStyle(headerStyle);
                Cell sum = totalRow.createCell(4);
                sum.setCellFormula("SUM(E2:E" + rowIdx + ")");
                sum.setCellStyle(headerStyle);
            }

            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
            wb.write(out);
        }
    }
}
