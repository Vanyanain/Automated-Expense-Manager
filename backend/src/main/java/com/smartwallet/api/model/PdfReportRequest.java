package com.smartwallet.api.model;

/**
 * Request body for server-side PDF rendering. {@code rowsJson} is a simple
 * tab-separated "label\tamount" per line, pre-formatted by the app.
 */
public record PdfReportRequest(
        String title,
        long fromDate,
        long toDate,
        String rowsJson
) {}
