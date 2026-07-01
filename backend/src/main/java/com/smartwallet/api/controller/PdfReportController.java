package com.smartwallet.api.controller;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;

import com.smartwallet.api.model.PdfReportRequest;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Renders a spending report to PDF server-side. This offloads the heavier iText
 * work from low-end phones; the request carries pre-aggregated rows as JSON so
 * the server never sees raw transaction detail beyond what the user exports.
 */
@RestController
@RequestMapping("/api/reports")
public class PdfReportController {

    @PostMapping("/pdf")
    public ResponseEntity<byte[]> renderPdf(@RequestBody PdfReportRequest request) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            try (PdfWriter writer = new PdfWriter(out);
                 PdfDocument pdf = new PdfDocument(writer);
                 Document doc = new Document(pdf)) {

                SimpleDateFormat df = new SimpleDateFormat("d MMM yyyy");
                doc.add(new Paragraph(request.title() != null ? request.title() : "Spending Report")
                        .setBold().setFontSize(20));
                doc.add(new Paragraph(df.format(new Date(request.fromDate()))
                        + "  —  " + df.format(new Date(request.toDate())))
                        .setFontSize(11).setFontColor(com.itextpdf.kernel.colors.ColorConstants.GRAY));

                // rowsJson is a simple "label\tamount" per line payload to keep the
                // contract trivial; the app formats currency before sending.
                Table table = new Table(UnitValue.createPercentArray(new float[]{3, 1}))
                        .useAllAvailableWidth();
                if (request.rowsJson() != null) {
                    for (String line : request.rowsJson().split("\n")) {
                        String[] parts = line.split("\t");
                        if (parts.length == 2) {
                            table.addCell(parts[0]);
                            table.addCell(parts[1]);
                        }
                    }
                }
                doc.add(table);
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(new byte[0]);
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"report.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(out.toByteArray());
    }
}
