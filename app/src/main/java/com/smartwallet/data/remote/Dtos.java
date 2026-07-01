package com.smartwallet.data.remote;

import com.google.gson.annotations.SerializedName;

import java.util.Map;

/**
 * Data-transfer objects shared by the Retrofit interface. Kept as small static
 * classes to avoid a proliferation of files.
 */
public final class Dtos {

    private Dtos() {}

    /** Exchange-rate response: base currency + map of code -> rate. */
    public static class RatesResponse {
        @SerializedName("base") public String base;
        @SerializedName("date") public String date;
        @SerializedName("rates") public Map<String, Double> rates;
    }

    /** Metadata returned after an encrypted backup upload. */
    public static class BackupResponse {
        @SerializedName("backupId") public String backupId;
        @SerializedName("sizeBytes") public long sizeBytes;
        @SerializedName("createdAt") public long createdAt;
    }

    /** A single backup entry in the user's backup list. */
    public static class BackupInfo {
        @SerializedName("backupId") public String backupId;
        @SerializedName("createdAt") public long createdAt;
        @SerializedName("sizeBytes") public long sizeBytes;
    }

    /** Request body for server-side PDF report rendering. */
    public static class PdfReportRequest {
        @SerializedName("title") public String title;
        @SerializedName("fromDate") public long fromDate;
        @SerializedName("toDate") public long toDate;
        @SerializedName("rowsJson") public String rowsJson;
    }
}
